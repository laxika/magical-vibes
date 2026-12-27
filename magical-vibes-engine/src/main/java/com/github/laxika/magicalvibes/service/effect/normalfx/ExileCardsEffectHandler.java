package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExileAccessScope;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LastKnownCardStats;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.action.PendingExileReturn;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Unified handler for {@link ExileCardsEffect}, dispatching on
 * {@link com.github.laxika.magicalvibes.model.effect.GraveyardExileScope}. Each branch preserves the
 * behaviour (and log strings) of the record it was collapsed from.
 *
 * <p>Records the {@link StepKind#EXILE} step: the cards exiled, their owners (the graveyards they left) and each card as
 * it last existed in its graveyard, read before any of the cards leave (CR 608.2h). A branch
 * whose player chooses the cards at a prompt ({@code OWN} and {@code TRIGGERING_PLAYER} with more matching cards than
 * the count, {@code EACH_OPPONENT_KEEP}) pauses at the end of its step: the graveyard choice adds each chosen card to
 * the step as it is exiled, and the resolution resumes once.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExileCardsEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final ExileService exileService;
    private final PermanentRemovalService permanentRemovalService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GraveyardReturnSupport graveyardReturnSupport;
    private final GraveyardService graveyardService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileCardsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ExileCardsEffect) effect;
        // The subject is read before this step's own (empty) result replaces an earlier exile step's.
        List<SubjectResolutionService.LocatedCard> subjectCards = e.cards() == null ? List.of()
                : subjectResolutionService.locatedCards(gameData, entry, e, e.cards());
        entry.recordStep(StepKind.EXILE, StepOutcome.NONE);
        switch (e.scope()) {
            case OWN -> resolveOwn(gameData, entry, e, entry.getControllerId());
            case TRIGGERING_PLAYER -> {
                if (entry.getTargetId() != null && gameData.playerIds.contains(entry.getTargetId())) {
                    resolveOwn(gameData, entry, e, entry.getTargetId());
                }
            }
            case OWN_ALL_MATCHING -> resolveOwnAllMatching(gameData, entry, e);
            case TARGET_CARDS_ANY_GRAVEYARD, TARGET_CARDS_CONTROLLER_GRAVEYARD ->
                    resolveTargetAnyGraveyardCards(gameData, entry, e);
            case TARGET_CARDS_OPPONENT_GRAVEYARD -> resolveTargetOpponentCards(gameData, entry, e);
            case TARGET_PLAYER_ENTIRE, DYING_CREATURE_CONTROLLER -> resolveTargetPlayerEntire(gameData, entry, e);
            case TARGET_PLAYER_ALL_MATCHING -> resolveTargetPlayerAllMatching(gameData, entry, e);
            case ALL_PLAYERS -> resolveAllGraveyards(gameData, entry, e);
            case ALL_OPPONENTS -> resolveAllOpponentsGraveyards(gameData, entry, e);
            case EACH_OPPONENT_KEEP -> resolveEachOpponentKeep(gameData, entry, e);
            // The cards are exiled in one event, so "one or more cards are put into exile" triggers once (CR 603.2c).
            case CARDS -> gameData.runAsSingleCardExileBatch(
                    () -> resolveSubjectCards(gameData, entry, e, subjectCards));
        }
    }

    /**
     * "Exile it from your graveyard", "that player exiles it": each card the card subject names that is in a graveyard,
     * a library or a hand is exiled into its owner's exile, tracked with the source permanent when the effect says so
     * and face down when it says so; a card the subject names elsewhere (a discarded card a replacement put into exile
     * instead) is not. A card exiled face down is named in no log line (CR 406.3), and the cards that came from a hand
     * are counted as such ("for each card exiled from their hand").
     */
    private void resolveSubjectCards(GameData gameData, StackEntry entry, ExileCardsEffect e,
                                     List<SubjectResolutionService.LocatedCard> cards) {
        Map<UUID, LastKnownCardStats> known = asInGraveyard(gameData, cards.stream()
                .filter(located -> located.zone() == Zone.GRAVEYARD)
                .map(SubjectResolutionService.LocatedCard::card)
                .toList());
        UUID sourcePermanentId = e.trackWithSource() ? entry.getSourcePermanentId() : null;
        // CR 610.3b: an "until it leaves" exile whose source already left moves nothing.
        if (e.untilSourceLeaves() && (sourcePermanentId == null
                || gameQueryService.findPermanentById(gameData, sourcePermanentId) == null
                && gameData.findPhasedOutPermanent(sourcePermanentId) == null)) {
            return;
        }
        for (SubjectResolutionService.LocatedCard located : cards) {
            Card card = located.card();
            Zone from = located.zone();
            switch (from) {
                case LIBRARY -> {
                    if (!gameData.playerDecks.get(located.ownerId()).remove(card)) {
                        continue;
                    }
                }
                case HAND -> {
                    if (!gameData.playerHands.getOrDefault(located.ownerId(), new ArrayList<>()).remove(card)) {
                        continue;
                    }
                }
                case GRAVEYARD -> permanentRemovalService.removeCardFromGraveyardByIdForExile(gameData, card.getId());
                default -> {
                    continue;
                }
            }
            if (e.faceDown() == ExileCardsEffect.FaceDown.YOU_MAY_LOOK) {
                exileService.exileCardFaceDown(gameData, located.ownerId(), card, sourcePermanentId,
                        entry.getControllerId());
                gameData.grantExileLookPermission(card.getId(), entry.getControllerId());
            } else if (e.faceDown() != null) {
                exileService.exileCardFaceDown(gameData, located.ownerId(), card, sourcePermanentId);
                if (e.faceDown() == ExileCardsEffect.FaceDown.SHUFFLED_PILE) {
                    gameData.recordExiledWithoutLook(card.getId());
                }
            } else if (sourcePermanentId != null) {
                exileService.exileCard(gameData, located.ownerId(), card, sourcePermanentId);
            } else {
                exileService.exileCard(gameData, located.ownerId(), card);
            }
            if (e.untilSourceLeaves() && from != Zone.LIBRARY) {
                // CR 610.3: it returns to the zone it was exiled from when the source leaves.
                gameData.addExileReturnOnPermanentLeave(sourcePermanentId, from == Zone.HAND
                        ? new PendingExileReturn(card, located.ownerId(), false, true)
                        : PendingExileReturn.toGraveyard(card, located.ownerId()));
            }
            imprint(gameData, entry, e, card);
            recordExiled(entry, List.of(card), located.ownerId(), known);
            if (from == Zone.HAND) {
                entry.addToStep(StepKind.EXILE, StepOutcome.NONE.withFromHand(1));
            }
            String owner = gameData.playerIdToName.get(located.ownerId());
            String zone = switch (from) {
                case LIBRARY -> "'s library";
                case HAND -> "'s hand";
                default -> "'s graveyard";
            };
            if (e.faceDown() != null) {
                gameLogService.append(gameData, GameLog.text(entry.getCard().getName() + " exiles a card from "
                        + owner + zone + " face down."));
            } else {
                gameLogService.append(gameData, GameLog.cardTextCard(entry.getCard(), " exiles ", card,
                        " from " + owner + zone + "."));
            }
        }
        if (e.faceDown() == ExileCardsEffect.FaceDown.SHUFFLED_PILE) {
            gameData.shuffleExilePile(sourcePermanentId);
        }
    }

    /**
     * {@code affectedPlayerId} exiles {@code count} of the cards in their graveyard that match the effect's filter,
     * choosing when more match. Tracked with the source permanent when the effect says so and the source is still on
     * the battlefield. The cards chosen at the prompt are added to the {@link StepKind#EXILE} step as they are chosen,
     * so the step ends with its result recorded.
     */
    private void resolveOwn(GameData gameData, StackEntry entry, ExileCardsEffect e, UUID affectedPlayerId) {
        int count = e.count();
        String playerName = gameData.playerIdToName.get(affectedPlayerId);
        List<Card> graveyard = gameData.playerGraveyards.get(affectedPlayerId);
        UUID sourceCardId = entry.getSourceObjectCardId();
        List<Card> candidates = graveyard == null ? List.of() : graveyard.stream()
                .filter(card -> e.filter() == null || predicateEvaluationService.matchesCardPredicate(
                        card, e.filter(), sourceCardId, gameData, entry.getControllerId()))
                .toList();

        if (candidates.isEmpty()) {
            String logEntry = playerName + " has no " + (e.filter() == null ? "" : "matching ")
                    + "cards in graveyard to exile.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} has no graveyard cards to exile", gameData.id, playerName);
            return;
        }

        UUID trackingPermanentId = e.trackWithSource() && entry.getSourcePermanentId() != null
                && gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()) != null
                ? entry.getSourcePermanentId() : null;
        if (candidates.size() <= count) {
            // Auto-exile all cards
            List<Card> toExile = new ArrayList<>(candidates);
            Map<UUID, LastKnownCardStats> known = asInGraveyard(gameData, toExile);
            graveyard.removeAll(toExile);
            graveyardService.notifyCardsExiledFromGraveyard(gameData, affectedPlayerId, toExile);
            UUID batchPlayerId = affectedPlayerId;
            gameData.runAsSingleCardExileBatch(() -> toExile.forEach(card -> {
                if (trackingPermanentId == null) {
                    exileService.exileCard(gameData, batchPlayerId, card);
                } else {
                    exileService.exileCard(gameData, batchPlayerId, card, trackingPermanentId);
                }
            }));
            recordExiled(entry, toExile, affectedPlayerId, known);
            GameLog.Builder builder = GameLog.builder().text(playerName + " exiles ");
            appendCardList(builder, toExile);
            builder.text(" from their graveyard.");
            gameLogService.append(gameData, builder.build());
            log.info("Game {} - {} auto-exiles {} cards from graveyard", gameData.id, playerName, toExile.size());
        } else {
            // Player must choose which cards to exile
            graveyardReturnSupport.beginGraveyardExileChoice(gameData, affectedPlayerId, candidates, count,
                    trackingPermanentId);
        }
    }

    private void resolveOwnAllMatching(GameData gameData, StackEntry entry, ExileCardsEffect e) {
        UUID playerId = entry.getControllerId();
        String playerName = gameData.playerIdToName.get(playerId);
        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        UUID sourcePermanentId = null;
        if (e.trackWithSource()
                && entry.getSourcePermanentId() != null
                && (gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()) != null
                || gameData.findPhasedOutPermanent(entry.getSourcePermanentId()) != null)) {
            sourcePermanentId = entry.getSourcePermanentId();
        }

        // CR 610.3b: the source already left the battlefield, so the cards don't move.
        if (e.untilSourceLeaves() && sourcePermanentId == null) {
            return;
        }

        if (graveyard == null || graveyard.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(playerName + " has no cards in graveyard to exile."));
            return;
        }

        List<Card> toExile = new ArrayList<>();
        for (Card card : graveyard) {
            if (e.filter() == null || predicateEvaluationService.matchesCardPredicate(card, e.filter(), null, gameData)) {
                toExile.add(card);
            }
        }

        if (toExile.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(playerName + " has no cards in graveyard to exile."));
            return;
        }

        Map<UUID, LastKnownCardStats> known = asInGraveyard(gameData, toExile);
        graveyard.removeAll(toExile);
        graveyardService.notifyCardsExiledFromGraveyard(gameData, playerId, toExile);
        for (Card card : toExile) {
            if (sourcePermanentId == null) {
                exileService.exileCard(gameData, playerId, card);
            } else {
                exileService.exileCard(gameData, playerId, card, sourcePermanentId);
                if (e.untilSourceLeaves()) {
                    gameData.addExileReturnOnPermanentLeave(sourcePermanentId,
                            PendingExileReturn.toGraveyard(card, playerId));
                }
            }
        }
        recordExiled(entry, toExile, playerId, known);

        GameLog.Builder builder = GameLog.builder().text(playerName + " exiles ");
        appendCardList(builder, toExile);
        builder.text(" from their graveyard.");
        gameLogService.append(gameData, builder.build());
        log.info("Game {} - {} exiles {} matching cards from graveyard", gameData.id, playerName, toExile.size());
    }

    private void resolveEachOpponentKeep(GameData gameData, StackEntry entry, ExileCardsEffect e) {
        UUID controllerId = entry.getControllerId();
        int keepCount = e.count();

        // Two-player engine: exactly one opponent. Each opponent keeps `keepCount` cards of their
        // choice in their graveyard and exiles the rest. Choosing which to exile is the exact
        // complement of choosing which to keep, so this reuses the standard graveyard-exile choice.
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(controllerId)) {
                continue;
            }
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            String playerName = gameData.playerIdToName.get(playerId);
            int size = graveyard == null ? 0 : graveyard.size();

            if (size <= keepCount) {
                String logEntry = playerName + " keeps their graveyard (" + size + " card"
                        + (size != 1 ? "s" : "") + "); nothing is exiled.";
                gameLogService.append(gameData, GameLog.text(logEntry));
                log.info("Game {} - {} keeps {} graveyard card(s); nothing exiled (each-opponent-keep)",
                        gameData.id, playerName, size);
                continue;
            }

            graveyardReturnSupport.beginGraveyardExileChoice(gameData, playerId, size - keepCount);
        }
    }

    /**
     * "Exile target card from a graveyard" ({@code count == 1}, single {@code targetId}) and its
     * multi-target flavour "exile up to N target cards from a single graveyard" ({@code count > 1},
     * targets riding in on {@code targetCardIds} — Rag Dealer). Each target that is no longer in a
     * graveyard, or no longer matches the filter, is simply skipped; a single-target effect with an
     * illegal target therefore still logs the fizzle it always did.
     */
    private void resolveTargetAnyGraveyardCards(GameData gameData, StackEntry entry, ExileCardsEffect e) {
        boolean controllerGraveyard = e.scope() == GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD;
        Integer triggerEventValue = triggerEventValue(entry);
        if (e.eventValueFilter() != null || controllerGraveyard) {
            entry.setEventValue(0);
        }

        List<UUID> targetCardIds = new ArrayList<>();
        if (entry.getTargetId() != null) {
            targetCardIds.add(entry.getTargetId());
        }
        for (UUID targetCardId : entry.getTargetCardIdsForEffect(e)) {
            if (!targetCardIds.contains(targetCardId)) {
                targetCardIds.add(targetCardId);
            }
        }
        for (UUID targetCardId : entry.getTargetIds()) {
            if (!targetCardIds.contains(targetCardId)) {
                targetCardIds.add(targetCardId);
            }
        }
        if (targetCardIds.isEmpty()) {
            return;
        }

        Map<UUID, LastKnownCardStats> known = targetsAsInGraveyard(gameData, targetCardIds);
        List<Card> exiledCards = new ArrayList<>();
        for (UUID targetCardId : targetCardIds) {
            Card targetCard = gameQueryService.findCardInGraveyardById(gameData, targetCardId);
            if (targetCard == null || !isTargetedGraveyardObject(gameData, entry, targetCardId)) {
                gameLogService.append(gameData, GameLog.text(entry.getDescription() + " fizzles (target no longer in a graveyard)."));
                continue;
            }

            UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, targetCard.getId());
            // The filter is judged as the target was chosen against it: with the ability's X, the trigger's event value
            // and its source, as it is or last existed ("creature card with mana value X", Sequence Engine; "less than
            // Nahiri's loyalty").
            if (e.filter() != null && !predicateEvaluationService.matchesCardPredicate(targetCard, e.filter(),
                    entry.getSourceObjectCardId(), gameData, graveyardOwnerId, entry.getSourcePermanentId(),
                    entry.getTriggeringPermanentPowerAtTrigger(), entry.getXValue(),
                    entry.getSourcePermanentSnapshot(), triggerEventValue)) {
                gameLogService.append(gameData, GameLog.text(entry.getDescription() + " fizzles (target is no longer a valid "
                                + CardPredicateUtils.describeFilter(e.filter()) + ")."));
                continue;
            }

            if (controllerGraveyard && !entry.getControllerId().equals(graveyardOwnerId)) {
                continue;
            }

            permanentRemovalService.removeCardFromGraveyardByIdForExile(gameData, targetCard.getId());

            // Add to graveyard owner's exiled cards
            if (graveyardOwnerId != null) {
                if (e.trackWithSource() && entry.getSourcePermanentId() != null) {
                    exileService.exileCard(gameData, graveyardOwnerId, targetCard, entry.getSourcePermanentId());
                } else {
                    exileService.exileCard(gameData, graveyardOwnerId, targetCard);
                }
                imprint(gameData, entry, e, targetCard);
            }
            if (controllerGraveyard && e.grantPlayPermissionUntilEndOfTurn()) {
                gameData.grantExilePlayPermission(targetCard.getId(), entry.getControllerId(), Duration.UNTIL_END_OF_TURN);
            }
            exiledCards.add(targetCard);
            recordExiled(entry, List.of(targetCard), graveyardOwnerId, known);
        }

        if (exiledCards.isEmpty()) {
            return;
        }

        if (e.putKickCounters()) {
            exiledCards.forEach(card -> gameData.addExiledCardCounters(card.getId(), CounterType.KICK, 1));
        }

        if (controllerGraveyard) {
            entry.setEventValue(exiledCards.size());
        } else if (e.eventValueFilter() != null) {
            int matchingExiledCards = (int) exiledCards.stream()
                    .filter(card -> predicateEvaluationService.matchesCardPredicate(
                            card, e.eventValueFilter(), null, gameData))
                    .count();
            entry.setEventValue(matchingExiledCards);
        }

        String playerName = gameData.playerIdToName.get(entry.getControllerId());
        GameLog.Builder builder = GameLog.builder().text(playerName + " exiles ");
        appendCardList(builder, exiledCards);
        builder.text(" from a graveyard.");
        gameLogService.append(gameData, builder.build());
    }

    /**
     * Whether the targeted card is still the graveyard object that was targeted: a card that left its graveyard and
     * came back is a new object (CR 400.7) and is not affected, whichever way its target was recorded.
     */
    private boolean isTargetedGraveyardObject(GameData gameData, StackEntry entry, UUID cardId) {
        return entry.isTargetCardSameGraveyardObject(cardId, gameData.graveyardEntryVersion(cardId));
    }

    private void resolveTargetOpponentCards(GameData gameData, StackEntry entry,
                                            ExileCardsEffect effect) {
        // A spell's single graveyard target rides on its target id ("exile target instant or sorcery card from an
        // opponent's graveyard", Flawless Forgery); an ability's on its target card ids.
        List<UUID> targetCardIds = new ArrayList<>();
        if (entry.getTargetId() != null && entry.getTargetZone() == Zone.GRAVEYARD) {
            targetCardIds.add(entry.getTargetId());
        }
        for (UUID targetCardId : entry.getTargetCardIdsForEffect(effect)) {
            if (!targetCardIds.contains(targetCardId)) {
                targetCardIds.add(targetCardId);
            }
        }
        String playerName = gameData.playerIdToName.get(entry.getControllerId());

        if (targetCardIds.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(entry.getDescription() + " fizzles (no targets)."));
            return;
        }

        Map<UUID, LastKnownCardStats> known = targetsAsInGraveyard(gameData, targetCardIds);
        List<Card> exiledCards = new ArrayList<>();
        for (UUID cardId : targetCardIds) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
            if (card == null) {
                continue;
            }
            if (!isTargetedGraveyardObject(gameData, entry, cardId)) {
                continue;
            }
            UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
            if (graveyardOwnerId == null || graveyardOwnerId.equals(entry.getControllerId())) {
                continue;
            }
            if (effect.filter() != null && !predicateEvaluationService.matchesCardPredicate(card, effect.filter(),
                    entry.getSourceObjectCardId(), gameData, graveyardOwnerId, entry.getSourcePermanentId(),
                    entry.getTriggeringPermanentPowerAtTrigger(), entry.getXValue(),
                    entry.getSourcePermanentSnapshot(), triggerEventValue(entry))) {
                continue;
            }
            UUID trackingPermanentId = effect.trackWithSource() ? entry.getSourcePermanentId() : null;
            if (graveyardReturnSupport.exileCardFromAnyGraveyard(gameData, cardId, card, trackingPermanentId)) {
                imprint(gameData, entry, effect, card);
                exiledCards.add(card);
                recordExiled(entry, List.of(card), graveyardOwnerId, known);
            }
        }

        if (!exiledCards.isEmpty()) {
            GameLog.Builder builder = GameLog.builder().text(playerName + " exiles ");
            appendCardList(builder, exiledCards);
            builder.text(" from an opponent's graveyard.");
            gameLogService.append(gameData, builder.build());
            log.info("Game {} - {} exiled {} cards from opponent's graveyard",
                    gameData.id, playerName, exiledCards.size());
        }
    }

    private void resolveTargetPlayerEntire(GameData gameData, StackEntry entry,
                                            ExileCardsEffect effect) {
        // "Its controller's graveyard": the dying creature's controller as it last existed (CR 603.10a).
        List<UUID> targetPlayerIds = effect.scope() == GraveyardExileScope.DYING_CREATURE_CONTROLLER
                ? entry.getTriggeringPermanentControllerId() == null ? List.of()
                : List.of(entry.getTriggeringPermanentControllerId())
                : entry.getTargetIds().isEmpty()
                ? entry.getTargetId() == null ? List.of() : List.of(entry.getTargetId())
                : entry.targetsForEffect(effect);
        for (UUID targetPlayerId : targetPlayerIds) {
            List<Card> graveyard = gameData.playerGraveyards.get(targetPlayerId);
            String playerName = gameData.playerIdToName.get(targetPlayerId);
            UUID sourcePermanentId = effect.trackWithSource()
                    && entry.getSourcePermanentId() != null
                    && gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()) != null
                    ? entry.getSourcePermanentId() : null;

            if (graveyard == null || graveyard.isEmpty()) {
                String logEntry = playerName + "'s graveyard is already empty.";
                gameLogService.append(gameData, GameLog.text(logEntry));
                continue;
            }

            List<Card> toExile = new ArrayList<>(graveyard);
            int count = toExile.size();
            Map<UUID, LastKnownCardStats> known = asInGraveyard(gameData, toExile);
            gameData.runAsSingleCardExileBatch(() -> toExile.forEach(card -> {
                if (sourcePermanentId == null) {
                    exileService.exileCard(gameData, targetPlayerId, card);
                } else {
                    exileService.exileCard(gameData, targetPlayerId, card, sourcePermanentId);
                }
            }));
            graveyard.clear();
            graveyardService.notifyCardsExiledFromGraveyard(gameData, targetPlayerId, toExile);
            recordExiled(entry, toExile, targetPlayerId, known);

            String logEntry = playerName + "'s graveyard is exiled (" + count + " card"
                    + (count != 1 ? "s" : "") + ").";
            gameLogService.append(gameData, GameLog.text(logEntry));

            log.info("Game {} - {}'s graveyard ({} cards) exiled", gameData.id, playerName, count);
        }
    }

    /**
     * "Exile all [matching] cards from target player's graveyard" (Crypt Incursion). The number of
     * cards exiled this way is recorded as the entry's event value so a following effect can read
     * "for each card exiled this way" via {@code EventValue}.
     */
    private void resolveTargetPlayerAllMatching(GameData gameData, StackEntry entry, ExileCardsEffect e) {
        UUID targetPlayerId = entry.getTargetId();
        List<Card> graveyard = gameData.playerGraveyards.get(targetPlayerId);
        String playerName = gameData.playerIdToName.get(targetPlayerId);
        UUID sourcePermanentId = e.trackWithSource()
                && entry.getSourcePermanentId() != null
                && gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()) != null
                ? entry.getSourcePermanentId() : null;
        List<AllowCastFromCardsExiledWithSourceEffect> persistentPermissions = e.trackWithSource()
                ? persistentExileCastPermissions(entry) : List.of();

        List<Card> toExile = new ArrayList<>();
        if (graveyard != null) {
            for (Card card : graveyard) {
                if (e.filter() == null || predicateEvaluationService.matchesCardPredicate(
                        card, e.filter(), null, gameData, targetPlayerId)) {
                    toExile.add(card);
                }
            }
        }

        int eventValue = e.eventValueFilter() == null
                ? toExile.size()
                : (int) toExile.stream()
                        .filter(card -> predicateEvaluationService.matchesCardPredicate(
                                card, e.eventValueFilter(), null, gameData))
                        .count();
        entry.setEventValue(eventValue);

        if (toExile.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(playerName + " has no cards in graveyard to exile."));
            return;
        }

        Map<UUID, LastKnownCardStats> known = asInGraveyard(gameData, toExile);
        graveyard.removeAll(toExile);
        graveyardService.notifyCardsExiledFromGraveyard(gameData, targetPlayerId, toExile);
        for (Card card : toExile) {
            if (sourcePermanentId == null) {
                exileService.exileCard(gameData, targetPlayerId, card);
            } else {
                exileService.exileCard(gameData, targetPlayerId, card, sourcePermanentId);
            }
            grantPersistentExileCastPermission(gameData, card, targetPlayerId,
                    entry.getControllerId(), persistentPermissions);
        }
        recordExiled(entry, toExile, targetPlayerId, known);

        GameLog.Builder builder = GameLog.builder().text(playerName + " exiles ");
        appendCardList(builder, toExile);
        builder.text(" from their graveyard.");
        gameLogService.append(gameData, builder.build());
        log.info("Game {} - {} cards exiled from {}'s graveyard", gameData.id, toExile.size(), playerName);
    }

    private List<AllowCastFromCardsExiledWithSourceEffect> persistentExileCastPermissions(
            StackEntry entry) {
        Card sourceCard = entry.getTargetingCard();
        if (sourceCard == null) {
            return List.of();
        }
        return sourceCard.getStaticEffects().stream()
                .filter(AllowCastFromCardsExiledWithSourceEffect.class::isInstance)
                .map(AllowCastFromCardsExiledWithSourceEffect.class::cast)
                .filter(AllowCastFromCardsExiledWithSourceEffect::persistsAfterSourceLeaves)
                .toList();
    }

    private void grantPersistentExileCastPermission(
            GameData gameData, Card card, UUID exilerId, UUID sourceControllerId,
            List<AllowCastFromCardsExiledWithSourceEffect> permissions) {
        for (AllowCastFromCardsExiledWithSourceEffect permission : permissions) {
            if (permission.ownOnly() && !sourceControllerId.equals(card.getOwnerId())) {
                continue;
            }
            if (!CastingPermissionService.permissionReaches(predicateEvaluationService, gameData,
                            card, permission)) {
                continue;
            }
            UUID permittedPlayer = permission.accessScope() == ExileAccessScope.EXILER
                    ? exilerId : sourceControllerId;
            gameData.grantExilePlayPermission(card.getId(), permittedPlayer, Duration.PERMANENT);
            gameData.updateExilePlayPermission(card.getId(),
                    granted -> CastingPermissionService.playableAs(card, granted, permission));
            if (permission.anyManaType()) {
                gameData.updateExilePlayPermission(card.getId(),
                        granted -> granted.withManaSpending(permission.manaSpending()));
            }
            if (permission.withoutPayingManaCost()) {
                gameData.setExilePlayWithoutPayingManaCost(card.getId(), true);
            }
            break;
        }
    }

    private void resolveAllGraveyards(GameData gameData, StackEntry entry, ExileCardsEffect effect) {
        int[] totalExiled = {0};
        UUID sourcePermanentId = effect.trackWithSource()
                && entry.getSourcePermanentId() != null
                && gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()) != null
                ? entry.getSourcePermanentId() : null;
        List<AllowCastFromCardsExiledWithSourceEffect> persistentPermissions = effect.trackWithSource()
                ? persistentExileCastPermissions(entry) : List.of();
        Map<UUID, LastKnownCardStats> known = allGraveyardsAsInGraveyard(gameData);
        graveyardService.beginGraveyardLeaveBatch(gameData);
        gameData.runAsSingleCardExileBatch(() -> {
            for (UUID playerId : gameData.orderedPlayerIds) {
                List<Card> graveyard = gameData.playerGraveyards.get(playerId);
                if (graveyard == null || graveyard.isEmpty()) continue;
                Set<UUID> battlefieldCards = effect.fromBattlefieldThisTurn()
                        ? com.github.laxika.magicalvibes.model.rules.DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(gameData.turnHistory())
                        : null;
                List<Card> toExile = new ArrayList<>();
                for (Card card : graveyard) {
                    if ((battlefieldCards == null || battlefieldCards.contains(card.getId()))
                            && (effect.filter() == null
                            || predicateEvaluationService.matchesCardPredicate(card, effect.filter(), null, gameData))) {
                        toExile.add(card);
                    }
                }
                if (toExile.isEmpty()) continue;
                for (Card card : toExile) {
                    if (sourcePermanentId == null) {
                        exileService.exileCard(gameData, playerId, card);
                    } else {
                        exileService.exileCard(gameData, playerId, card, sourcePermanentId);
                    }
                    grantPersistentExileCastPermission(gameData, card, playerId,
                            entry.getControllerId(), persistentPermissions);
                    totalExiled[0]++;
                }
                graveyard.removeAll(toExile);
                graveyardService.notifyCardsExiledFromGraveyard(gameData, playerId, toExile);
                recordExiled(entry, toExile, playerId, known);
            }
        });
        graveyardService.endGraveyardLeaveBatch(gameData);
        entry.setEventValue(totalExiled[0]);
        if (totalExiled[0] > 0) {
            String logEntry = "All graveyards are exiled (" + totalExiled[0] + " card"
                    + (totalExiled[0] != 1 ? "s" : "") + ").";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - All graveyards exiled ({} cards) by {}",
                    gameData.id, totalExiled[0], entry.getCard().getName());
        } else {
            String logEntry = "All graveyards are already empty.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - All graveyards already empty when {} resolved",
                    gameData.id, entry.getCard().getName());
        }
    }

    /**
     * An exile with an ability link records it on the card exiled with the source (a borrowed imprint's gained link,
     * CR 607.5). An imprinting exile makes the card the source permanent's imprinted card ("the exiled card") and
     * records it under the {@link CardSubject.ExiledWithSource#IMPRINT} link, so the source's "cards exiled with it" reads only what its
     * imprint exiled (CR 607.2a); a resolving spell with no source permanent remembers it on its own card, for its
     * delayed trigger (Surge to Victory).
     */
    private void imprint(GameData gameData, StackEntry entry, ExileCardsEffect e, Card card) {
        if (e.abilityLink() != null && e.trackWithSource() && entry.getSourcePermanentId() != null) {
            gameData.linkExiledCardToAbility(card.getId(), e.abilityLink());
        }
        if (!e.imprint()) {
            return;
        }
        if (entry.getSourcePermanentId() != null) {
            gameData.linkExiledCardToAbility(card.getId(), CardSubject.ExiledWithSource.IMPRINT);
            exileService.setImprintedCardOnPermanent(gameData, entry.getSourcePermanentId(), card);
        } else {
            gameData.setImprintedCard(entry.getCard(), card);
        }
    }

    /**
     * The value of the event a triggered ability triggered on ("mana value equal to the damage dealt", Soundwave), read
     * before this step writes its own count; {@code null} for a spell or an activated ability.
     */
    private static Integer triggerEventValue(StackEntry entry) {
        return entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY ? entry.getEventValue() : null;
    }

    /**
     * Adds {@code cards}, exiled from {@code ownerId}'s graveyard, to the {@link StepKind#EXILE} step's outcome, each
     * as {@code known} read it in the graveyard before the cards left.
     */
    private static void recordExiled(StackEntry entry, List<Card> cards, UUID ownerId,
                                     Map<UUID, LastKnownCardStats> known) {
        if (cards.isEmpty()) {
            return;
        }
        entry.addToStep(StepKind.EXILE, StepOutcome.ofObjects(
                cards.stream().map(Card::getId).toList(), ownerId == null ? List.of() : List.of(ownerId))
                .withLastKnownCards(cards.stream().map(card -> known.get(card.getId()))
                        .filter(Objects::nonNull).toList()));
    }

    /** Each of {@code cards} as it is now in its graveyard, by card id, read before any of them leaves. */
    private Map<UUID, LastKnownCardStats> asInGraveyard(GameData gameData, Collection<Card> cards) {
        Map<UUID, LastKnownCardStats> known = new HashMap<>();
        gameQueryService.asInGraveyard(gameData, cards).forEach(card -> known.put(card.cardId(), card));
        return known;
    }

    /** The targeted cards still in a graveyard, each as it is now there. */
    private Map<UUID, LastKnownCardStats> targetsAsInGraveyard(GameData gameData, List<UUID> targetCardIds) {
        List<Card> cards = new ArrayList<>();
        for (UUID targetCardId : targetCardIds) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, targetCardId);
            if (card != null) {
                cards.add(card);
            }
        }
        return asInGraveyard(gameData, cards);
    }

    /** Every card in every graveyard as it is now there, for a sweep whose cards all leave at once. */
    private Map<UUID, LastKnownCardStats> allGraveyardsAsInGraveyard(GameData gameData) {
        List<Card> cards = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard != null) {
                cards.addAll(graveyard);
            }
        }
        return asInGraveyard(gameData, cards);
    }

    /** Appends {@code cards} to {@code builder} as comma-separated card segments. */
    private static void appendCardList(GameLog.Builder builder, List<Card> cards) {
        for (int i = 0; i < cards.size(); i++) {
            if (i > 0) {
                builder.text(", ");
            }
            builder.card(cards.get(i));
        }
    }

    private void resolveAllOpponentsGraveyards(GameData gameData, StackEntry entry,
                                                ExileCardsEffect effect) {
        UUID controllerId = entry.getControllerId();
        UUID sourcePermanentId = effect.trackWithSource() ? entry.getSourcePermanentId() : null;
        List<UUID> exiledCardIds = new ArrayList<>();
        Map<UUID, LastKnownCardStats> known = allGraveyardsAsInGraveyard(gameData);

        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(controllerId)) continue;

            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard.isEmpty()) continue;

            List<Card> toExile = new ArrayList<>(graveyard);
            int count = toExile.size();
            for (Card card : toExile) {
                exiledCardIds.add(card.getId());
                if (sourcePermanentId == null) {
                    exileService.exileCard(gameData, playerId, card);
                } else {
                    exileService.exileCard(gameData, playerId, card, sourcePermanentId);
                }
            }
            graveyard.clear();
            graveyardService.notifyCardsExiledFromGraveyard(gameData, playerId, toExile);
            recordExiled(entry, toExile, playerId, known);

            String playerName = gameData.playerIdToName.get(playerId);
            String logEntry = playerName + "'s graveyard is exiled (" + count + " card" + (count != 1 ? "s" : "") + ").";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {}'s graveyard ({} cards) exiled by ExileCardsEffect(ALL_OPPONENTS)",
                    gameData.id, playerName, count);
        }
        entry.setResolutionExiledCardIds(exiledCardIds);
    }
}
