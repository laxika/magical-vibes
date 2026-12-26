package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordToChosenCreatureUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingDiscard;
import com.github.laxika.magicalvibes.model.PlayersAsked;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.effect.DiscardToTopOfLibraryInsteadEffect;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DiscardFollowUp;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardsFromTargetHandEffect;
import com.github.laxika.magicalvibes.model.effect.EnterBattlefieldOnDiscardEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentMayPlayCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import com.github.laxika.magicalvibes.model.Permanent;

/**
 * Shared draw/discard/reveal/choice helpers used by every PlayerInteraction effect handler
 * and by input services (e.g. CardChoiceHandlerService).
 *
 * <p>Extracted verbatim from PlayerInteractionResolutionService; behavior is identical.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlayerInteractionSupport {

    private final DrawService drawService;
    private final GraveyardService graveyardService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final CardRevealService cardRevealService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    public void applyOpponentMayPlayCreature(GameData gameData, UUID controllerId) {

        UUID opponentId = gameQueryService.getOpponentId(gameData, controllerId);
        resolvePlayerMayPlayCreature(gameData, opponentId);
    
    }

    public void applyOpponentMayPlayCreature(GameData gameData, UUID controllerId,
                                             OpponentMayPlayCreatureEffect effect) {

        UUID opponentId = gameQueryService.getOpponentId(gameData, controllerId);
        if (effect.predicate() == null) {
            resolvePlayerMayPlayCreature(gameData, opponentId);
        } else {
            resolvePlayerMayPlayCreature(gameData, opponentId, effect.predicate(), effect.label());
        }
    }
    public void applyPutCardToBattlefield(GameData gameData, UUID playerId, PutCardToBattlefieldEffect effect) {
        applyPutCardToBattlefield(gameData, playerId, effect, 0, null);
    }

    public void applyPutCardToBattlefield(GameData gameData, UUID playerId, PutCardToBattlefieldEffect effect, int xValue,
                                          UUID sourceEquipmentCardId) {
        applyPutCardToBattlefield(gameData, playerId, effect, xValue, sourceEquipmentCardId, null);
    }

    public void applyPutCardToBattlefield(GameData gameData, UUID playerId, PutCardToBattlefieldEffect effect,
                                          int xValue, Integer maxManaValue, UUID sourceEquipmentCardId,
                                          UUID sourceCardId, UUID blockingAttackerId) {
        applyPutCardToBattlefield(gameData, playerId, effect, xValue, maxManaValue, sourceEquipmentCardId,
                sourceCardId, null, null, blockingAttackerId, ignored -> true, null);
    }

    public void applyPutCardToBattlefield(GameData gameData, UUID playerId, PutCardToBattlefieldEffect effect, int xValue,
                                          UUID sourceEquipmentCardId, UUID sourceCardId) {
        applyPutCardToBattlefield(gameData, playerId, effect, xValue, sourceEquipmentCardId, sourceCardId,
                null, null, null, ignored -> true);
    }

    public void applyPutCardToBattlefield(GameData gameData, UUID playerId, PutCardToBattlefieldEffect effect, int xValue,
                                          UUID sourceEquipmentCardId, UUID sourceCardId,
                                          Predicate<Card> additionalFilter) {
        applyPutCardToBattlefield(gameData, playerId, effect, xValue, sourceEquipmentCardId, sourceCardId,
                null, null, null, additionalFilter);
    }

    public void applyPutCardToBattlefield(GameData gameData, UUID playerId, PutCardToBattlefieldEffect effect,
                                          int xValue, UUID sourceEquipmentCardId, UUID sourceCardId,
                                          CardEffect thenEffect, CardPredicate thenCondition) {
        applyPutCardToBattlefield(gameData, playerId, effect, xValue, sourceEquipmentCardId, sourceCardId,
                thenEffect, thenCondition, null, ignored -> true);
    }

    public void applyPutCardToBattlefield(GameData gameData, UUID playerId, PutCardToBattlefieldEffect effect, int xValue,
                                          UUID sourceEquipmentCardId, UUID sourceCardId, UUID blockingAttackerId) {
        applyPutCardToBattlefield(gameData, playerId, effect, xValue, sourceEquipmentCardId, sourceCardId,
                null, null, blockingAttackerId, ignored -> true);
    }

    private void applyPutCardToBattlefield(GameData gameData, UUID playerId, PutCardToBattlefieldEffect effect,
                                           int xValue, UUID sourceEquipmentCardId, UUID sourceCardId,
                                           CardEffect thenEffect, CardPredicate thenCondition,
                                           UUID blockingAttackerId, Predicate<Card> additionalFilter) {
        applyPutCardToBattlefield(gameData, playerId, effect, xValue, null, sourceEquipmentCardId, sourceCardId,
                thenEffect, thenCondition, blockingAttackerId, additionalFilter, null);
    }

    public void applyPutCardToBattlefield(GameData gameData, UUID playerId, PutCardToBattlefieldEffect effect,
                                           int xValue, Integer maxManaValue, UUID sourceEquipmentCardId,
                                           UUID sourceCardId, CardEffect thenEffect, CardPredicate thenCondition,
                                           UUID blockingAttackerId, Predicate<Card> additionalFilter, UUID sourcePermanentId) {
        applyPutCardToBattlefield(gameData, playerId, effect, xValue, maxManaValue, sourceEquipmentCardId,
                sourceCardId, thenEffect, thenCondition, blockingAttackerId, additionalFilter, sourcePermanentId, null);
    }

    public void applyPutCardToBattlefield(GameData gameData, UUID playerId, PutCardToBattlefieldEffect effect,
                                           int xValue, Integer maxManaValue, UUID sourceEquipmentCardId,
                                           UUID sourceCardId, CardEffect thenEffect, CardPredicate thenCondition,
                                           UUID blockingAttackerId, Predicate<Card> additionalFilter, UUID sourcePermanentId,
                                           Permanent sourcePermanentSnapshot) {

        List<Card> hand = gameData.playerHands.get(playerId);
        List<Integer> validIndices = new ArrayList<>();
        if (hand != null) {
            for (int i = 0; i < hand.size(); i++) {
                Card handCard = hand.get(i);
                boolean matches = sourcePermanentSnapshot == null
                        ? predicateEvaluationService.matchesCardPredicate(
                                handCard, effect.predicate(), sourceCardId, gameData, playerId)
                        : predicateEvaluationService.matchesCardPredicate(handCard, effect.predicate(), sourceCardId,
                                gameData, playerId, sourcePermanentId, null, xValue, sourcePermanentSnapshot);
                if (!matches) {
                    continue;
                }
                if (!additionalFilter.test(handCard)) {
                    continue;
                }
                if (gameData.heldHandBattlefieldPuts.stream()
                        .anyMatch(held -> held.card().getId().equals(handCard.getId()))) {
                    continue;
                }
                // Mind into Matter: "mana value X or less".
                if (effect.maxManaValueBoundedByX() && gameData.manaValueOf(handCard) > xValue) {
                    continue;
                }
                if (effect.maxManaValue() != null
                        && (maxManaValue == null || gameData.manaValueOf(handCard) > maxManaValue)) {
                    continue;
                }
                validIndices.add(i);
            }
        }

        if (validIndices.isEmpty()) {
            String playerName = gameData.playerIdToName.get(playerId);
            gameLogService.append(gameData, GameLog.putsNoCardOntoBattlefield(playerName));
            log.info("Game {} - {} has no {} cards in hand for hand-to-battlefield effect", gameData.id, playerName, effect.label());
            return;
        }

        String tappedSuffix = effect.enterTapped() && effect.enterAttacking() ? " tapped and attacking"
                : effect.enterTapped() ? " tapped"
                : effect.enterAttacking() ? " attacking"
                : "";
        if (effect.enterBlocking()) {
            tappedSuffix += " blocking that creature";
        }
        boolean repeats = effect.drawAndRepeat() || effect.putAnyNumber();
        String prompt = effect.cloaked()
                ? "Choose a card from your hand to cloak."
                : effect.drawAndRepeat()
                ? "You may put a " + effect.label() + " card from your hand onto the battlefield" + tappedSuffix
                + ". If you do, draw a card and repeat this process."
                : effect.putAnyNumber()
                ? "Choose a " + effect.label() + " card from your hand to put onto the battlefield" + tappedSuffix
                + " (or decline to finish)."
                : "Choose a " + effect.label() + " card from your hand to put onto the battlefield" + tappedSuffix + ".";
        UUID attachEquipmentCardId = effect.attachSourceEquipment() ? sourcePermanentId : null;
        UUID returnExiledSourceCardId = effect.returnExiledSourceIfSacrificed()
                && gameData.pendingEffectResolutionEntry != null
                ? gameData.pendingEffectResolutionEntry.getCard().getId() : null;
        boolean persistentHaste = effect.grantHaste();
        if (effect.grantHaste() && effect.hasteUntilEndOfTurn() && thenEffect == null) {
            persistentHaste = false;
            thenEffect = new GrantKeywordToChosenCreatureUntilEndOfTurnEffect(Keyword.HASTE, null);
            thenCondition = null;
        }
        playerInputService.beginCardChoice(gameData, playerId, validIndices, prompt, effect.enterTapped(),
                persistentHaste, effect.sacrificeAtEndStep(), attachEquipmentCardId, effect.enterAttacking(),
                effect.drawAndRepeat(), repeats ? effect.predicate() : null,
                repeats ? effect.label() : null, effect.putAnyNumber(), effect.faceDown(),
                effect.faceDownPower(), effect.faceDownToughness(), effect.faceDownCardTypes(),
                returnExiledSourceCardId, effect.returnToHandAtEndStep(), effect.cloaked(),
                thenEffect, thenCondition, effect.enterTappedAndAttackingIf(), blockingAttackerId,
                sourcePermanentId, effect.untapSourceIfEnteredCardHasAnySubtype(),
                // The entered permanent remembers the permanent whose ability put it there ("if it wasn't put onto
                // the battlefield with this ability").
                sourcePermanentId != null,
                // "Put this card from your hand onto the battlefield" is an instruction, not a "you may" choice.
                effect.predicate() instanceof CardIsSelfPredicate);

    }
    public void applyPutCardToBattlefield(GameData gameData, UUID playerId, PutCardToBattlefieldEffect effect,
            int xValue, UUID sourceEquipmentCardId, UUID sourceCardId,
            CardEffect thenEffect, CardPredicate thenCondition, UUID blockingAttackerId,
            Predicate<Card> additionalFilter, UUID sourcePermanentId) {
        applyPutCardToBattlefield(gameData, playerId, effect, xValue, null, sourceEquipmentCardId,
                sourceCardId, thenEffect, thenCondition, blockingAttackerId, additionalFilter, sourcePermanentId);
    }

    public void resolvePlayerMayPlayCreature(GameData gameData, UUID playerId) {

        List<Card> hand = gameData.playerHands.get(playerId);

        List<Integer> creatureIndices = new ArrayList<>();
        if (hand != null) {
            for (int i = 0; i < hand.size(); i++) {
                if (gameQueryService.cardHasType(hand.get(i), CardType.CREATURE, gameData)) {
                    creatureIndices.add(i);
                }
            }
        }

        if (creatureIndices.isEmpty()) {
            String playerName = gameData.playerIdToName.get(playerId);
            gameLogService.append(gameData, GameLog.putsNoCardOntoBattlefield(playerName));
            log.info("Game {} - {} has no creatures in hand for creature-choice effect", gameData.id, playerName);
            return;
        }

        String prompt = "You may put a creature card from your hand onto the battlefield.";
        playerInputService.beginCardChoice(gameData, playerId, creatureIndices, prompt);
    
    }

    private void resolvePlayerMayPlayCreature(GameData gameData, UUID playerId,
                                              CardPredicate predicate, String label) {

        List<Card> hand = gameData.playerHands.get(playerId);
        List<Integer> validIndices = new ArrayList<>();
        if (hand != null) {
            for (int i = 0; i < hand.size(); i++) {
                Card handCard = hand.get(i);
                if (predicateEvaluationService.matchesCardPredicate(handCard, predicate, handCard.getId(), gameData)) {
                    validIndices.add(i);
                }
            }
        }

        if (validIndices.isEmpty()) {
            String playerName = gameData.playerIdToName.get(playerId);
            gameLogService.append(gameData, GameLog.putsNoCardOntoBattlefield(playerName));
            log.info("Game {} - {} has no {} cards in hand for creature-choice effect", gameData.id, playerName, label);
            return;
        }

        String prompt = "You may put a " + label + " card from your hand onto the battlefield.";
        playerInputService.beginCardChoice(gameData, playerId, validIndices, prompt);
    }
    public void applyDrawCards(GameData gameData, UUID playerId, int amount) {
        drawService.resolveDrawCards(gameData, playerId, amount);
    }
    public void resolveDiscardCards(GameData gameData, UUID playerId, int amount) {
        resolveDiscardCards(gameData, playerId, amount, DiscardFollowUp.NONE);
    }

    public void resolveDiscardCards(GameData gameData, UUID playerId, int amount, DiscardFollowUp followUp) {
        resolveDiscardCards(gameData, playerId, amount, followUp, (CardType) null);
    }

    public void resolveDiscardCards(GameData gameData, UUID playerId, int amount,
                                    DiscardFollowUp followUp, CardType stopAfterDiscardingType) {

        resolveDiscardCards(gameData, playerId, amount, followUp, stopAfterDiscardingType, null);
    }

    public void resolveDiscardCards(GameData gameData, UUID playerId, int amount,
                                    DiscardFollowUp followUp, CardPredicate stopAfterDiscardingPredicate) {

        resolveDiscardCards(gameData, playerId, amount, followUp, null, stopAfterDiscardingPredicate);
    }

    private void resolveDiscardCards(GameData gameData, UUID playerId, int amount,
                                     DiscardFollowUp followUp, CardType stopAfterDiscardingType,
                                     CardPredicate stopAfterDiscardingPredicate) {

        if (gameData.discardCausedByOpponent && gameQueryService.isDiscardPrevented(gameData, playerId)) {
            return;
        }

        List<Card> hand = gameData.playerHands.get(playerId);
        if (hand == null || hand.isEmpty()) {
            String logEntry = gameData.playerIdToName.get(playerId) + " has no cards to discard.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            return;
        }

        if (stopAfterDiscardingType == null && stopAfterDiscardingPredicate == null) {
            playerInputService.beginDiscardChoice(gameData, playerId, amount, followUp);
        } else if (stopAfterDiscardingPredicate != null) {
            playerInputService.beginDiscardChoice(gameData, playerId, amount, followUp,
                    stopAfterDiscardingPredicate);
        } else {
            playerInputService.beginDiscardChoice(gameData, playerId, amount, followUp,
                    stopAfterDiscardingType);
        }

    }

    public void resolveDiscardCards(GameData gameData, UUID playerId, int amount,
                                    List<Integer> validIndices) {
        if (gameData.discardCausedByOpponent && gameQueryService.isDiscardPrevented(gameData, playerId)) {
            return;
        }
        if (validIndices.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(playerId) + " has no eligible cards to discard."));
            return;
        }
        playerInputService.beginDiscardChoice(gameData, playerId, validIndices,
                "Choose a card to discard.", Math.min(amount, validIndices.size()));
    }

    public void resolveRandomDiscardCards(GameData gameData, UUID playerId, String sourceName, int amount) {

        if (gameData.discardCausedByOpponent && gameQueryService.isDiscardPrevented(gameData, playerId)) {
            return;
        }

        List<Card> hand = gameData.playerHands.get(playerId);
        String playerName = gameData.playerIdToName.get(playerId);

        if (hand == null || hand.isEmpty()) {
            String logEntry = playerName + " has no cards to discard.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            return;
        }

        List<Card> randomOrder = new ArrayList<>(hand);
        Collections.shuffle(randomOrder, ThreadLocalRandom.current());
        List<Card> discarded = randomOrder.subList(0, Math.clamp(amount, 0, randomOrder.size()));
        log.info("Game {} - {} discards {} at random ({})", gameData.id, playerName,
                discarded.stream().map(Card::getName).toList(), sourceName);
        discardCards(gameData, playerId, discarded, " at random.", null);
    }

    /** {@code playerId} discards exactly these cards from their hand, as one event. */
    public void discardCards(GameData gameData, UUID playerId, List<Card> cards) {
        discardCards(gameData, playerId, cards, ".", null);
    }

    /**
     * {@code playerId} discards exactly these cards from their hand, as one event ({@link #discardTogether(GameData,
     * List)}).
     *
     * @param cardLogEnd how the log line of each card ends, or {@code null} for no line per card
     * @param summaryLog the log line of the whole discard, or {@code null} for none
     * @return whether the cards are discarded or will be once the player's questions are answered; {@code false} when
     *         nothing can make the player discard them
     */
    public boolean discardCards(GameData gameData, UUID playerId, List<Card> cards, String cardLogEnd,
                                String summaryLog) {
        if (cards.isEmpty()
                || gameData.discardCausedByOpponent && gameQueryService.isDiscardPrevented(gameData, playerId)) {
            return false;
        }
        discardTogether(gameData, List.of(discardOf(gameData, playerId, cards, cardLogEnd, summaryLog)));
        return true;
    }

    /**
     * Each player discards exactly their cards of {@code cardsByPlayer} from their hand, all of them at once (CR 101.4),
     * as an effect of {@code controllerId}'s makes them; a player nothing can make discard keeps theirs.
     */
    public void discardCards(GameData gameData, Map<UUID, List<Card>> cardsByPlayer, UUID controllerId) {
        List<PendingDiscard> discards = new ArrayList<>();
        cardsByPlayer.forEach((playerId, cards) -> {
            gameData.discardCausedByOpponent = !playerId.equals(controllerId);
            if (!cards.isEmpty() && !(gameData.discardCausedByOpponent
                    && gameQueryService.isDiscardPrevented(gameData, playerId))) {
                discards.add(discardOf(gameData, playerId, cards, ".", null));
            }
        });
        discardTogether(gameData, discards);
    }

    /** Everyone {@code asked} has chosen: the cards they chose are discarded, all of them at once. */
    public void discardChosenCards(GameData gameData, PlayersAsked asked, UUID controllerId) {
        Map<UUID, List<Card>> chosen = new LinkedHashMap<>();
        for (PlayersAsked.Cards cards : asked.answers(PlayersAsked.Cards.class)) {
            List<Card> hand = gameData.playerHands.getOrDefault(cards.playerId(), List.of());
            chosen.put(cards.playerId(), cards.cardIds().stream()
                    .flatMap(cardId -> hand.stream().filter(card -> card.getId().equals(cardId)))
                    .toList());
        }
        discardCards(gameData, chosen, controllerId);
    }

    /** A discard of {@code cards}, with the ones their owner may put on top of their library instead to be asked about. */
    private PendingDiscard discardOf(GameData gameData, UUID playerId, List<Card> cards, String cardLogEnd,
                                     String summaryLog) {
        boolean asks = graveyardService.findDiscardToLibraryReplacementSource(gameData, playerId) != null;
        return new PendingDiscard(playerId, cards, gameData.discardCausedByOpponent,
                asks ? cards.stream().filter(card -> !card.isToken()).map(Card::getId).toList() : List.of(),
                Map.of(), cardLogEnd, summaryLog);
    }

    /**
     * These discards happen at once. Where a replacement lets a player put a discarded card on top of their library
     * instead (Library of Leng), they are first asked about each card, and no card leaves any hand before the last
     * answer ({@link GameData#pendingDiscards}): the resolution then waits, as for any "you may" it queues.
     */
    private void discardTogether(GameData gameData, List<PendingDiscard> discards) {
        if (gameData.pendingDiscards.isEmpty() && discards.stream().noneMatch(PendingDiscard::awaitsAnswer)) {
            makeDiscards(gameData, discards);
            return;
        }
        gameData.pendingDiscards.addAll(discards);
        for (PendingDiscard discard : discards) {
            gameData.discardCausedByOpponent = discard.causedByOpponent();
            for (Card card : discard.cards()) {
                if (discard.awaits(card.getId())) {
                    gameData.pendingMayAbilities.add(new PendingMayAbility(
                            graveyardService.findDiscardToLibraryReplacementSource(gameData, discard.playerId()),
                            discard.playerId(),
                            List.of(new DiscardToTopOfLibraryInsteadEffect()),
                            GameText.builder()
                                    .text("Put ")
                                    .ref(FaceDownVisibility.ref(gameData, card))
                                    .text(" on top of your library instead of into your graveyard?")
                                    .build(),
                            card.getId(), (String) null, (UUID) null));
                }
            }
        }
    }

    /**
     * Records whether the player who discards {@code cardId} puts it on top of their library instead of into their
     * graveyard. After the last such answer every waiting discard happens (CR 101.4); a player who put two or more
     * cards on top is then asked for their order (CR 401.4).
     */
    public void answerDiscardToLibrary(GameData gameData, UUID cardId, boolean onLibrary) {
        for (int i = 0; i < gameData.pendingDiscards.size(); i++) {
            PendingDiscard pending = gameData.pendingDiscards.get(i);
            if (pending.awaits(cardId)) {
                gameData.pendingDiscards.set(i, pending.withAnswer(cardId, onLibrary));
                break;
            }
        }
        if (gameData.pendingDiscards.stream().anyMatch(PendingDiscard::awaitsAnswer)) {
            return;
        }
        List<PendingDiscard> discards = List.copyOf(gameData.pendingDiscards);
        gameData.pendingDiscards.clear();
        makeDiscards(gameData, discards);
    }

    private void makeDiscards(GameData gameData, List<PendingDiscard> discards) {
        gameData.rulesEvents.beginBatch();
        try {
            for (PendingDiscard discard : discards) {
                gameData.discardCausedByOpponent = discard.causedByOpponent();
                makeDiscard(gameData, discard);
            }
        } finally {
            gameData.rulesEvents.endBatch();
        }
    }

    private void makeDiscard(GameData gameData, PendingDiscard discard) {
        UUID playerId = discard.playerId();
        List<Card> hand = gameData.playerHands.get(playerId);
        List<Card> discarded = discard.cards().stream().filter(hand::remove).toList();
        List<Card> onLibrary = new ArrayList<>();
        List<Card> bottomed = new ArrayList<>();
        gameData.beginDiscardEvent(playerId);
        for (Card card : discarded) {
            boolean goesOnLibrary = discard.goesOnLibrary(card.getId());
            // The player chose between the two replacements by answering for the library (CR 616.1).
            if (!goesOnLibrary && entersInsteadOfBeingDiscarded(gameData, card)) {
                battlefieldEntryService.putPermanentOntoBattlefieldFromOpponentDiscard(
                        gameData, playerId, new Permanent(card));
                gameLogService.append(gameData, GameLog.textCardText(gameData.playerIdToName.get(playerId)
                        + " discards ", card, " — it enters the battlefield instead."));
                gameData.discarded(playerId, card);
                if (gameQueryService.cardHasType(card, CardType.CREATURE, gameData)) {
                    battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, playerId, card, null, false);
                }
                continue;
            }
            graveyardService.discardCard(gameData, playerId, card, goesOnLibrary, bottomed);
            if (goesOnLibrary && gameData.isDiscardedIntoLibrary(playerId, card)) {
                onLibrary.addFirst(card);
            }
            if (discard.cardLogEnd() != null) {
                // A card put on top of the library isn't revealed, so the log doesn't name it.
                gameLogService.append(gameData, goesOnLibrary
                        ? GameLog.text(gameData.playerIdToName.get(playerId) + " discards a card" + discard.cardLogEnd())
                        : GameLog.textCardText(gameData.playerIdToName.get(playerId) + " discards ", card,
                                discard.cardLogEnd()));
            }
            gameData.discarded(playerId, card);
        }
        gameData.finishDiscardEvent();
        if (discard.summaryLog() != null) {
            gameLogService.append(gameData, GameLog.text(discard.summaryLog()));
        }
        graveyardService.orderDiscardedAtLibraryBottom(gameData, playerId, bottomed);
        if (onLibrary.size() > 1) {
            gameData.queueInteraction(new PendingInteraction.LibraryReorder(playerId, onLibrary, false, playerId,
                    "Put the cards you discarded on top of your library in any order.", 0, null, false, false,
                    Zone.LIBRARY, null));
        }
    }

    /** Whether {@code card} enters the battlefield instead, as an opponent makes its owner discard it (Obstinate Baloth). */
    private static boolean entersInsteadOfBeingDiscarded(GameData gameData, Card card) {
        return gameData.discardCausedByOpponent && card.getStaticEffects(Zone.HAND).stream()
                .anyMatch(EnterBattlefieldOnDiscardEffect.class::isInstance);
    }

    /**
     * "Target player reveals their hand." The whole hand is revealed to all players via the game
     * log; nothing further happens (Thoughtcutter Agent).
     */
    public void resolveRevealHand(GameData gameData, UUID playerId) {
        cardRevealService.revealHandToAllPlayers(gameData, playerId);
    }

    /**
     * Struggle for Sanity: reveals the targeted player's hand and begins the alternating exile
     * (the targeted player picks first). No-op on an empty hand.
     */
    public void resolveAlternatingHandExile(GameData gameData, StackEntry entry) {
        UUID targetPlayerId = entry.getTargetId();
        UUID controllerId = entry.getControllerId();
        List<Card> hand = gameData.playerHands.get(targetPlayerId);
        String targetName = gameData.playerIdToName.get(targetPlayerId);

        if (hand == null || hand.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(targetName + " reveals their hand. It is empty."));
            return;
        }

        GameLog.Builder revealBuilder = GameLog.builder().text(targetName + " reveals their hand: ");
        appendCardList(revealBuilder, hand);
        revealBuilder.text(".");
        gameLogService.append(gameData, revealBuilder.build());
        cardRevealService.revealToAllPlayers(
                gameData, targetPlayerId, GameEventFact.RevealZone.HAND, hand);

        beginAlternatingHandExile(gameData, targetPlayerId, targetPlayerId, controllerId,
                List.of(), List.of());
    }

    /**
     * Begins the next pick of the alternating hand exile over the target's current hand, or applies
     * the two accumulated piles when the hand is empty. Returns {@code true} when a pick was begun.
     */
    public boolean beginAlternatingHandExile(GameData gameData, UUID decidingPlayerId, UUID targetPlayerId,
                                             UUID controllerId, List<UUID> targetExiledIds,
                                             List<UUID> controllerExiledIds) {
        List<Card> hand = gameData.playerHands.get(targetPlayerId);
        if (hand == null || hand.isEmpty()) {
            return false;
        }
        List<Integer> validIndices = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            validIndices.add(i);
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.AlternatingHandExileChoice(
                decidingPlayerId, targetPlayerId, controllerId, validIndices,
                new ArrayList<>(targetExiledIds), new ArrayList<>(controllerExiledIds)));
        return true;
    }

    public void resolveHandRevealAndChoose(GameData gameData, StackEntry entry,
                                             int count, List<CardType> excludedTypes, List<CardType> includedTypes,
                                             CardPredicate filter, boolean discardMode, boolean exileMode, UUID sourcePermanentId) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, false, 0);
    }

    /**
     * Same flow, but with {@code declineFallbackDiscardCount > 0} the pick is optional and the
     * target player discards that many cards of their own choice when the caster declines or when
     * their hand offers no legal choice (Nightsnare).
     */
    public void resolveHandRevealAndChoose(GameData gameData, StackEntry entry,
                                             int count, List<CardType> excludedTypes, List<CardType> includedTypes,
                                             CardPredicate filter, boolean discardMode, boolean exileMode,
                                             UUID sourcePermanentId, int declineFallbackDiscardCount) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, false, declineFallbackDiscardCount);
    }

    public void resolveHandRevealAndChoose(GameData gameData, StackEntry entry,
                                             int count, List<CardType> excludedTypes, List<CardType> includedTypes,
                                             CardPredicate filter, boolean discardMode, boolean exileMode,
                                             UUID sourcePermanentId, boolean optional) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, optional,
                0, false);
    }

    public void resolveHandRevealAndChoose(GameData gameData, StackEntry entry,
                                             int count, List<CardType> excludedTypes, List<CardType> includedTypes,
                                             CardPredicate filter, boolean discardMode, boolean exileMode,
                                             UUID sourcePermanentId, boolean optional,
                                             boolean imprintOnSource) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, optional,
                0, imprintOnSource);
    }

    /**
     * {@code optional} lets the caster stop early ("choose up to X cards", Reap Intellect).
     */
    public void resolveHandRevealAndChoose(GameData gameData, StackEntry entry,
                                             int count, List<CardType> excludedTypes, List<CardType> includedTypes,
                                             CardPredicate filter, boolean discardMode, boolean exileMode, UUID sourcePermanentId,
                                             boolean optional, int declineFallbackDiscardCount) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, optional,
                declineFallbackDiscardCount, false);
    }

    public void resolveHandRevealAndChoose(GameData gameData, StackEntry entry,
                                             int count, List<CardType> excludedTypes, List<CardType> includedTypes,
                                             CardPredicate filter, boolean discardMode, boolean exileMode, UUID sourcePermanentId,
                                             boolean optional, int declineFallbackDiscardCount,
                                             boolean imprintOnSource) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, optional,
                declineFallbackDiscardCount, imprintOnSource, true);
    }

    public void resolveHandRevealAndChoose(GameData gameData, StackEntry entry,
                                             int count, List<CardType> excludedTypes, List<CardType> includedTypes,
                                             CardPredicate filter, boolean discardMode, boolean exileMode, UUID sourcePermanentId,
                                             boolean optional, int declineFallbackDiscardCount,
                                             boolean imprintOnSource,
                                             boolean grantPlayPermission, boolean returnAtNextEndStep) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, optional,
                declineFallbackDiscardCount, imprintOnSource, true, false,
                grantPlayPermission, returnAtNextEndStep);
    }

    public void resolveHandRevealAndChoose(GameData gameData, StackEntry entry,
                                             int count, List<CardType> excludedTypes, List<CardType> includedTypes,
                                             CardPredicate filter, boolean discardMode, boolean exileMode,
                                             UUID sourcePermanentId, boolean optional,
                                             int declineFallbackDiscardCount, boolean imprintOnSource,
                                             boolean grantPlayPermission, boolean returnAtNextEndStep,
                                             int exilePlayOpponentTax) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, optional,
                declineFallbackDiscardCount, imprintOnSource, true, false,
                grantPlayPermission, returnAtNextEndStep, exilePlayOpponentTax);
    }

    /**
     * True when the effect currently resolving is a {@link com.github.laxika.magicalvibes.model.effect.MayEffect}
     * whose handler already looked at the hand before the player decided (see
     * {@link ChooseCardsFromTargetHandEffect#looksAtHandBeforeMayChoice()}).
     */
    private boolean isResolvingRevealMatchingOnly(StackEntry entry) {
        int index = entry.getResolvingEffectIndex();
        List<CardEffect> effects = entry.getEffectsToResolve();
        return index >= 0 && index < effects.size()
                && effects.get(index) instanceof ChooseCardsFromTargetHandEffect choose
                && choose.revealMatchingOnly();
    }

    private boolean isInsideMayThatLooksAtHandFirst(StackEntry entry) {
        int index = entry.getResolvingEffectIndex();
        List<CardEffect> effects = entry.getEffectsToResolve();
        return index >= 0 && index < effects.size()
                && effects.get(index) instanceof com.github.laxika.magicalvibes.model.effect.MayEffect may
                && may.wrapped() instanceof ChooseCardsFromTargetHandEffect hand
                && hand.looksAtHandBeforeMayChoice();
    }

    /**
     * The player whose hand the resolving "target player reveals their hand" step looks at: the target of its own
     * target group, or the entry's one targeted player where the step has no group. {@code null} when that player is no
     * longer a legal target.
     */
    public UUID handChoiceTarget(GameData gameData, StackEntry entry) {
        if (entry.getTargetId() != null || entry.getResolvingEffectTargetGroup() != null
                || entry.getTargetIds() == null) {
            return entry.getTargetId();
        }
        return entry.getTargetIds().stream()
                .filter(gameData.playerIds::contains)
                .findFirst()
                .orElse(null);
    }

    public void resolveHandRevealAndChooseWithChosenCardThen(GameData gameData, StackEntry entry,
                                                              int count, List<CardType> excludedTypes,
                                                              List<CardType> includedTypes, CardPredicate filter,
                                                              boolean discardMode, boolean exileMode,
                                                              UUID sourcePermanentId, boolean optional,
                                                              int declineFallbackDiscardCount, boolean imprintOnSource,
                                                              boolean revealHand, boolean grantPlayPermission,
                                                              boolean returnAtNextEndStep, int exilePlayOpponentTax,
                                                              CardPredicate chosenCardCondition,
                                                              CardEffect chosenCardThenEffect) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, optional,
                declineFallbackDiscardCount, imprintOnSource, revealHand, false,
                grantPlayPermission, returnAtNextEndStep, exilePlayOpponentTax,
                chosenCardCondition, chosenCardThenEffect, null, null);
    }

    public void resolveHandRevealAndChooseWithChosenCardThen(GameData gameData, StackEntry entry,
                                                              int count, List<CardType> excludedTypes,
                                                              List<CardType> includedTypes, CardPredicate filter,
                                                              boolean discardMode, boolean exileMode,
                                                              UUID sourcePermanentId, boolean optional,
                                                              int declineFallbackDiscardCount, boolean imprintOnSource,
                                                              boolean revealHand, boolean grantPlayPermission,
                                                              boolean returnAtNextEndStep, int exilePlayOpponentTax,
                                                              CardPredicate chosenCardCondition,
                                                              CardEffect chosenCardThenEffect,
                                                              boolean keepInHand) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, optional,
                declineFallbackDiscardCount, imprintOnSource, revealHand, false,
                grantPlayPermission, returnAtNextEndStep, exilePlayOpponentTax,
                chosenCardCondition, chosenCardThenEffect, null, null, keepInHand);
    }

    public void resolveHandRevealAndChooseOrElse(GameData gameData, StackEntry entry,
                                                  int count, List<CardType> excludedTypes,
                                                  List<CardType> includedTypes, CardPredicate filter,
                                                  CardEffect elseEffect, CardEffect currentEffect) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                true, false, null, true, 0, false, true, false,
                false, false, 0, null, null, elseEffect, currentEffect);
    }

    public void resolveHandLookAndChoose(GameData gameData, StackEntry entry,
            int count, List<CardType> excludedTypes, List<CardType> includedTypes,
            CardPredicate filter, boolean discardMode, boolean exileMode,
            UUID sourcePermanentId, int declineFallbackDiscardCount) {
        resolveHandLookAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, false, declineFallbackDiscardCount);
    }

    public void resolveHandLookAndChoose(GameData gameData, StackEntry entry,
            int count, List<CardType> excludedTypes, List<CardType> includedTypes,
            CardPredicate filter, boolean discardMode, boolean exileMode,
            UUID sourcePermanentId, boolean optional, int declineFallbackDiscardCount) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, optional, declineFallbackDiscardCount, false, false);
    }

    public void resolveHandRevealAndChooseToShuffleIntoLibrary(GameData gameData, StackEntry entry,
                                                               int count) {
        resolveHandRevealAndChoose(gameData, entry, count, List.of(), List.of(), null,
                false, false, null, false, 0, false, true, true, false, false);
    }

    public void resolveHandRevealAndChoose(GameData gameData, StackEntry entry,
                                             int count, List<CardType> excludedTypes, List<CardType> includedTypes,
                                             CardPredicate filter, boolean discardMode, boolean exileMode, UUID sourcePermanentId,
                                             boolean optional, int declineFallbackDiscardCount,
                                             boolean imprintOnSource,
                                             boolean revealHand) {

        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, optional,
                declineFallbackDiscardCount, imprintOnSource, revealHand, false, false, false);
    }

    private void resolveHandRevealAndChoose(GameData gameData, StackEntry entry,
                                             int count, List<CardType> excludedTypes, List<CardType> includedTypes,
                                             CardPredicate filter, boolean discardMode, boolean exileMode, UUID sourcePermanentId,
                                             boolean optional, int declineFallbackDiscardCount,
                                             boolean imprintOnSource,
                                             boolean revealHand, boolean shuffleIntoLibraryMode,
                                             boolean grantPlayPermission, boolean returnAtNextEndStep) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, optional,
                declineFallbackDiscardCount, imprintOnSource, revealHand, shuffleIntoLibraryMode,
                grantPlayPermission, returnAtNextEndStep, 0);
    }

    private void resolveHandRevealAndChoose(GameData gameData, StackEntry entry,
                                             int count, List<CardType> excludedTypes, List<CardType> includedTypes,
                                             CardPredicate filter, boolean discardMode, boolean exileMode, UUID sourcePermanentId,
                                             boolean optional, int declineFallbackDiscardCount,
                                             boolean imprintOnSource,
                                             boolean revealHand, boolean shuffleIntoLibraryMode,
                                             boolean grantPlayPermission, boolean returnAtNextEndStep,
                                             int exilePlayOpponentTax) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, optional,
                declineFallbackDiscardCount, imprintOnSource, revealHand, shuffleIntoLibraryMode,
                grantPlayPermission, returnAtNextEndStep, exilePlayOpponentTax,
                null, null, null, null);
    }

    private void resolveHandRevealAndChoose(GameData gameData, StackEntry entry,
                                             int count, List<CardType> excludedTypes,
                                             List<CardType> includedTypes, CardPredicate filter,
                                             boolean discardMode, boolean exileMode,
                                             UUID sourcePermanentId, boolean optional,
                                             int declineFallbackDiscardCount, boolean imprintOnSource,
                                             boolean revealHand, boolean shuffleIntoLibraryMode,
                                             boolean grantPlayPermission, boolean returnAtNextEndStep,
                                             int exilePlayOpponentTax,
                                             CardPredicate chosenCardCondition,
                                             CardEffect chosenCardThenEffect,
                                             CardEffect declineEffect,
                                             CardEffect currentEffect) {
        resolveHandRevealAndChoose(gameData, entry, count, excludedTypes, includedTypes, filter,
                discardMode, exileMode, sourcePermanentId, optional,
                declineFallbackDiscardCount, imprintOnSource, revealHand, shuffleIntoLibraryMode,
                grantPlayPermission, returnAtNextEndStep, exilePlayOpponentTax,
                chosenCardCondition, chosenCardThenEffect, declineEffect, currentEffect, false);
    }

    private void resolveHandRevealAndChoose(GameData gameData, StackEntry entry,
                                             int count, List<CardType> excludedTypes,
                                             List<CardType> includedTypes, CardPredicate filter,
                                             boolean discardMode, boolean exileMode,
                                             UUID sourcePermanentId, boolean optional,
                                             int declineFallbackDiscardCount, boolean imprintOnSource,
                                             boolean revealHand, boolean shuffleIntoLibraryMode,
                                             boolean grantPlayPermission, boolean returnAtNextEndStep,
                                             int exilePlayOpponentTax,
                                             CardPredicate chosenCardCondition,
                                             CardEffect chosenCardThenEffect,
                                             CardEffect declineEffect,
                                             CardEffect currentEffect,
                                             boolean keepInHand) {

        boolean effectiveOptional = optional || declineFallbackDiscardCount > 0 || declineEffect != null;
        UUID targetPlayerId = handChoiceTarget(gameData, entry);
        if (targetPlayerId == null) {
            return;
        }
        UUID casterId = entry.getControllerId();
        List<Card> hand = gameData.playerHands.get(targetPlayerId);
        String targetName = gameData.playerIdToName.get(targetPlayerId);
        String casterName = gameData.playerIdToName.get(casterId);
        // A card chosen to stay in the hand is only chosen: what happens to it is the steps after the choice.
        String action = keepInHand ? "." : " to " + (exileMode ? "exile"
                : shuffleIntoLibraryMode ? "shuffle into their library" : "discard") + ".";

        boolean alreadyLookedAtHand = !revealHand && isInsideMayThatLooksAtHandFirst(entry);

        if (hand == null || hand.isEmpty()) {
            String logEntry = revealHand
                    ? targetName + " reveals their hand. It is empty."
                    : casterName + " looks at " + targetName + "'s hand. It is empty.";
            if (!alreadyLookedAtHand) {
                gameLogService.append(gameData, GameLog.text(logEntry));
            }
            log.info("Game {} - {} looks at {}'s empty hand", gameData.id, casterName, targetName);
            insertDeclineEffect(entry, currentEffect, declineEffect);
            return;
        }

        boolean revealsMatchingOnly = revealHand && isResolvingRevealMatchingOnly(entry);
        if (revealHand && !revealsMatchingOnly) {
            cardRevealService.revealHandToAllPlayers(gameData, targetPlayerId);
        } else if (!revealsMatchingOnly && !alreadyLookedAtHand) {
            cardRevealService.lookAtHand(gameData, casterId, targetPlayerId);
        }

        if (discardMode && gameData.discardCausedByOpponent && gameQueryService.isDiscardPrevented(gameData, targetPlayerId)) {
            insertDeclineEffect(entry, currentEffect, declineEffect);
            return;
        }

        // Build valid indices based on included or excluded types, then the optional predicate filter
        UUID sourceCardId = entry.getCard() != null ? entry.getCard().getId() : null;
        List<Integer> validIndices = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            Card handCard = hand.get(i);
            boolean typeMatches;
            if (!includedTypes.isEmpty()) {
                // Included mode: card must match at least one included type
                typeMatches = includedTypes.stream()
                        .anyMatch(type -> gameQueryService.cardHasType(handCard, type, gameData));
            } else {
                typeMatches = excludedTypes.stream()
                        .noneMatch(type -> gameQueryService.cardHasType(handCard, type, gameData));
            }
            if (typeMatches
                    && (filter == null || predicateEvaluationService.matchesCardPredicate(
                    handCard, filter, sourceCardId, gameData, targetPlayerId, null, null, entry.getXValue()))) {
                validIndices.add(i);
            }
        }

        if (revealsMatchingOnly) {
            cardRevealService.revealMatchingHandCardsToAllPlayers(gameData, targetPlayerId,
                    validIndices.stream().map(hand::get).toList());
        }

        if (validIndices.isEmpty()) {
            String noValidEntry = casterName + " cannot choose a card (" + targetName + "'s hand contains no valid choices).";
            gameLogService.append(gameData, GameLog.text(noValidEntry));
            log.info("Game {} - {}'s hand has no valid choices for {}", gameData.id, targetName, casterName);
            // No legal choice means the caster doesn't choose one, so the fallback discard applies.
            if (declineFallbackDiscardCount > 0) {
                resolveDiscardCards(gameData, targetPlayerId, declineFallbackDiscardCount);
            } else {
                insertDeclineEffect(entry, currentEffect, declineEffect);
            }
            return;
        }

        int cardsToChoose = Math.min(count, validIndices.size());

        boolean choiceOptional = effectiveOptional;
        String choicePrompt;
        if (!includedTypes.isEmpty()) {
            String typeNames = includedTypes.stream()
                    .map(CardType::getDisplayName)
                    .reduce((a, b) -> a + " or " + b)
                    .orElse("card");
            choicePrompt = (choiceOptional ? "You may choose a " : "Choose a ") + typeNames.toLowerCase()
                    + " card" + action;
        } else if (shuffleIntoLibraryMode || !excludedTypes.contains(CardType.LAND)) {
            choicePrompt = (choiceOptional ? "You may choose a card" : "Choose a card") + action;
        } else {
            choicePrompt = (choiceOptional ? "You may choose a nonland card" : "Choose a nonland card") + action;
        }
        // sourcePermanentId tracks exile-until-source-leaves effects or an imprint.
        PendingInteraction.RevealedHandChoice interaction = new PendingInteraction.RevealedHandChoice(
                casterId, targetPlayerId, validIndices, cardsToChoose, discardMode, exileMode,
                List.of(), sourcePermanentId, choicePrompt, effectiveOptional,
                declineFallbackDiscardCount, choosableFilterFor(filter, excludedTypes),
                imprintOnSource, shuffleIntoLibraryMode, grantPlayPermission, returnAtNextEndStep,
                exilePlayOpponentTax, false, declineEffect, chosenCardCondition, chosenCardThenEffect, 0,
                keepInHand);
        interactionHandlerRegistry.begin(gameData, interaction);

        log.info("Game {} - {} choosing {} card(s) from {}'s hand{}",
                gameData.id, casterName, cardsToChoose, targetName, action);
    
    }

    /**
     * Restriction a revealed-hand choice keeps on every follow-up pick: the caller's filter plus an
     * exclusion for each excluded card type, so "choose a nonland card" stays nonland across picks.
     */
    private static CardPredicate choosableFilterFor(CardPredicate filter, List<CardType> excludedTypes) {
        CardPredicate result = filter;
        for (CardType excludedType : excludedTypes) {
            CardPredicate notType = new CardNotPredicate(new CardTypePredicate(excludedType));
            result = result == null ? notType : new CardAllOfPredicate(List.of(result, notType));
        }
        return result;
    }

    private void insertDeclineEffect(StackEntry entry, CardEffect currentEffect, CardEffect declineEffect) {
        if (declineEffect == null || currentEffect == null) {
            return;
        }
        List<CardEffect> effects = entry.getEffectsToResolve();
        for (int i = 0; i < effects.size(); i++) {
            if (effects.get(i) == currentEffect) {
                entry.insertEffectsToResolve(i + 1, List.of(declineEffect));
                return;
            }
        }
    }

    /**
     * Revealing Eye: the caster reveals the target opponent's hand and may choose a matching card
     * for that player to discard and draw.
     */
    /**
     * Begins the shared reveal-and-choose flow. The target picks which cards to reveal; if they
     * hold {@code revealCount} or fewer, their whole hand is selected and the controller's choice
     * begins immediately.
     */
    public void beginRevealCardsChooseDiscard(GameData gameData, StackEntry entry, int revealCount, int discardCount) {
        UUID targetPlayerId = entry.getTargetId();
        UUID controllerId = entry.getControllerId();
        List<Card> hand = gameData.playerHands.get(targetPlayerId);
        String targetName = gameData.playerIdToName.get(targetPlayerId);

        if (hand == null || hand.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(targetName + " reveals their hand. It is empty."));
            log.info("Game {} - {}'s hand is empty for reveal-and-discard", gameData.id, targetName);
            return;
        }

        // A discard forced by an opponent enables replacement effects (e.g. Obstinate Baloth).
        if (!gameQueryService.canEffectCauseDiscard(gameData, targetPlayerId, controllerId)) {
            gameLogService.append(gameData, GameLog.text(targetName + " can't be made to discard cards."));
            log.info("Game {} - {} can't be made to discard by reveal-and-discard", gameData.id, targetName);
            return;
        }
        gameData.discardCausedByOpponent = !controllerId.equals(targetPlayerId);

        if (hand.size() <= revealCount) {
            // Whole hand is revealed â€” no choice for the target player.
            List<UUID> revealedCardIds = hand.stream().map(Card::getId).toList();
            beginRevealCardsDiscardStage(gameData, targetPlayerId, controllerId, revealedCardIds, discardCount);
            return;
        }

        List<Integer> validIndices = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            validIndices.add(i);
        }

        // The reveal-stage interaction stashes the controller's discard count in remainingCount's
        // sibling â€” carried forward once the reveal picks complete (see the discard-stage begin).
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.RevealCardsDiscardChoice(
                targetPlayerId, targetPlayerId, controllerId, true, validIndices, revealCount,
                new ArrayList<>(), discardCount));

        log.info("Game {} - {} choosing {} cards to reveal for reveal-and-discard",
                gameData.id, targetName, revealCount);
    }

    /**
     * Reveals exactly the selected set and begins the controller's choice over it (the rest of the
     * target's hand stays hidden).
     */
    public boolean beginRevealCardsDiscardStage(GameData gameData, UUID targetPlayerId,
                                                UUID controllerId, List<UUID> revealedCardIds, int discardCount) {
        List<Card> hand = gameData.playerHands.get(targetPlayerId);
        String targetName = gameData.playerIdToName.get(targetPlayerId);

        List<Card> revealedCards = revealedCardIds.stream()
                .map(id -> hand.stream().filter(c -> c.getId().equals(id)).findFirst().orElse(null))
                .filter(java.util.Objects::nonNull)
                .toList();
        GameLog.Builder revealBuilder = GameLog.builder().text(targetName + " reveals ");
        appendCardList(revealBuilder, revealedCards);
        revealBuilder.text(".");
        gameLogService.append(gameData, revealBuilder.build());

        List<Integer> validIndices = new ArrayList<>();
        for (int i = 0; i < revealedCardIds.size(); i++) {
            validIndices.add(i);
        }

        int toDiscard = Math.min(discardCount, validIndices.size());
        if (toDiscard == 0) {
            return false;
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.RevealCardsDiscardChoice(
                controllerId, targetPlayerId, controllerId, false, validIndices, toDiscard,
                new ArrayList<>(revealedCardIds), toDiscard));
        return true;
    }

    private static void appendCardList(GameLog.Builder builder, List<Card> cards) {
        for (int i = 0; i < cards.size(); i++) {
            if (i > 0) {
                builder.text(", ");
            }
            builder.card(cards.get(i));
        }
    }
}
