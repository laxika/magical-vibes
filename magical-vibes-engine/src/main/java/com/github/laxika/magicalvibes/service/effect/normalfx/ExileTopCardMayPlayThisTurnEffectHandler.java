package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Oracle's Vault: exile the top card of the controller's library; until end of turn the controller
 * may play that card (any type). The free variant additionally lets it be cast without paying its
 * mana cost. Another library ("that player exiles the top card of their library", Fallen Shinobi): each player the
 * effect's {@code library} names exiles from their own, in APNAP order, and the controller (or the player the effect's
 * {@code player} names, as the effect resolves) may play the cards for the effect's duration, whose "your" is that
 * player's (face down, that player may look at them); with no such player, nothing is exiled. A cast filter permits
 * only cards castable as a matching spell, a play limit groups the permitted cards, and "choose one of them" ends the
 * step on the holder's choice of the one card that may be played.
 * Records the {@link StepKind#EXILE} step: the cards exiled and their owners.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExileTopCardMayPlayThisTurnEffectHandler implements NormalEffectHandlerBean {

    private final ExileService exileService;
    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final SubjectResolutionService subjectResolutionService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTopCardMayPlayThisTurnEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ExileTopCardMayPlayThisTurnEffect exileEffect = (ExileTopCardMayPlayThisTurnEffect) effect;
        entry.recordStep(StepKind.EXILE, StepOutcome.NONE);
        Permanent source = entry.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        int count = amountEvaluationService.evaluate(gameData, exileEffect.count(),
                AmountContext.forStackEntry(entry, source));
        if (count <= 0) {
            return;
        }
        UUID holderId = subjectResolutionService.player(gameData, entry, effect, exileEffect.player());
        if (holderId == null) {
            return;
        }
        List<UUID> exiledIds = new ArrayList<>();
        List<UUID> permittedIds = new ArrayList<>();
        for (UUID libraryOwnerId : subjectResolutionService.players(gameData, entry, effect, exileEffect.library())) {
            exileFrom(gameData, exileEffect, entry, source, count, libraryOwnerId, holderId, exiledIds, permittedIds);
        }
        String holderName = gameData.playerIdToName.get(holderId);
        if (exileEffect.chooseOne()) {
            if (!exiledIds.isEmpty()) {
                // The exile is done and recorded; the step ends on the choice of the one card that may be played.
                interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.one(holderId,
                        gameData.exiledCards(exiledIds),
                        GameText.plain("Choose a card exiled this way to play " + choicePeriod(exileEffect.duration())
                                + "."),
                        new CardChoiceContext.MayPlayExiledCard(exileEffect.duration(),
                                exileEffect.withoutPayingManaCost(),
                                AnyManaSpending.of(exileEffect.anyManaType(), exileEffect.asThoughAnyColor()))));
            }
        } else if (exileEffect.playLimit() > 0 && !permittedIds.isEmpty()) {
            gameData.registerExilePlayPermissionGroup(UUID.randomUUID(), exileEffect.playLimit(), permittedIds);
            gameLogService.append(gameData, GameLog.text(holderName + " may "
                    + (exileEffect.castOnly() ? "cast " : "play ")
                    + (exileEffect.playLimit() == 1 ? "one" : "up to " + exileEffect.playLimit())
                    + " of those cards" + (exileEffect.withoutPayingManaCost() ? " without paying its mana cost" : "")
                    + durationText(gameData, holderId, exileEffect.duration()) + "."));
        }
    }

    private static String choicePeriod(Duration duration) {
        return Duration.UNTIL_END_OF_TURN.equals(duration) ? "until the end of this turn"
                : Duration.UNTIL_YOUR_NEXT_END_STEP.equals(duration) ? "until your next end step"
                : Duration.PERMANENT.equals(duration) ? "for as long as it remains exiled"
                : "until the end of your next turn";
    }

    private void exileFrom(GameData gameData, ExileTopCardMayPlayThisTurnEffect exileEffect, StackEntry entry,
                           Permanent source, int count, UUID libraryOwnerId, UUID holderId, List<UUID> exiledIds,
                           List<UUID> permittedIds) {
        boolean withoutPaying = exileEffect.withoutPayingManaCost();
        Duration duration = exileEffect.duration();
        List<Card> deck = gameData.playerDecks.get(libraryOwnerId);
        String ownerName = gameData.playerIdToName.get(libraryOwnerId);

        if (deck == null || deck.isEmpty()) {
            gameLogService.append(gameData,
                    GameLog.text(ownerName + "'s library is empty — nothing to exile."));
            return;
        }

        String verb = exileEffect.castOnly() ? "cast" : "play";
        String player = libraryOwnerId.equals(holderId) ? "" : gameData.playerIdToName.get(holderId) + " ";
        boolean notePerCard = !exileEffect.chooseOne() && exileEffect.playLimit() == 0;
        String playNote = " (" + player + "may " + verb + " it"
                + (withoutPaying ? " without paying its mana cost" : "")
                + durationText(gameData, holderId, duration) + ")";

        for (int i = 0; i < count && !deck.isEmpty(); i++) {
            Card topCard = deck.removeFirst();
            if (exileEffect.faceDown()) {
                exileService.exileCardFaceDown(gameData, libraryOwnerId, topCard, null, holderId);
            } else {
                exileService.exileCard(gameData, libraryOwnerId, topCard);
            }
            entry.addToStep(StepKind.EXILE,
                    StepOutcome.ofObjects(List.of(topCard.getId()), List.of(libraryOwnerId)));
            exiledIds.add(topCard.getId());

            boolean permitted = !exileEffect.chooseOne() && permits(gameData, exileEffect, topCard);
            if (permitted) {
                permittedIds.add(topCard.getId());
                if (exileEffect.faceDown()) {
                    // "You may look at and play that card": the player may go on looking at it (CR 406.3).
                    gameData.grantExileLookPermission(topCard.getId(), holderId);
                }
                // Play permission for the effect's duration ("you may cast": not for a land card).
                gameData.grantExilePlayPermission(topCard.getId(), holderId, duration);
                CardPredicate spellFilter = exileEffect.castOnly()
                        ? CastingPermissionService.castOnlySpellFilter(topCard, exileEffect.castFilter())
                        : exileEffect.castFilter();
                if (spellFilter != null) {
                    gameData.updateExilePlayPermission(topCard.getId(),
                            granted -> granted.withSpellFilter(spellFilter));
                }
                if (exileEffect.duringTurnsLoreCounterPutOnSource() && source != null) {
                    gameData.grantExilePlayPermissionRenewalOnLoreCounter(topCard.getId(), source.getId(), holderId);
                }
                if (exileEffect.permissionCondition() != null) {
                    gameData.updateExilePlayPermission(topCard.getId(),
                            granted -> granted.withCondition(exileEffect.permissionCondition()));
                }
                if (exileEffect.forLife()) {
                    gameData.updateExilePlayPermission(topCard.getId(),
                            granted -> granted.withForLifeEqualToManaValue(true));
                }
                boolean freeCast = withoutPaying || exileEffect.freeCastFilter() != null
                        && predicateEvaluationService.matchesCardPredicate(
                                topCard, exileEffect.freeCastFilter(), null, gameData);
                if (freeCast) {
                    gameData.setExilePlayWithoutPayingManaCost(topCard.getId(), true);
                    // "You may play that card. You may cast [it] without paying its mana cost": it may be paid for too.
                    gameData.updateExilePlayPermission(topCard.getId(),
                            granted -> granted.withFreeCastOptional(!withoutPaying));
                } else if (exileEffect.anyManaType() && CastingPermissionService.castPermissionReaches(topCard, true)) {
                    // A land card's Adventure, or the card cast face down, is a spell this permission casts, so mana of
                    // any type may pay for it.
                    gameData.grantExileManaSpending(topCard.getId(), holderId, duration, exileEffect.manaSpending());
                }
            }

            GameLog.Builder line = GameLog.builder().text(ownerName + " exiles ");
            if (exileEffect.faceDown()) {
                line.text("a card face down");
            } else {
                line.card(topCard);
            }
            gameLogService.append(gameData, line
                    .text(" from the top of their library" + (permitted && notePerCard ? playNote : "") + ".")
                    .build());
            log.info("Game {} - {} exiles {} from library top (withoutPaying={}, duration={})",
                    gameData.id, ownerName, topCard.getName(), withoutPaying, duration);
        }
    }

    /**
     * Whether an exiled card gets the permission: with a cast filter, when it can be cast as a matching spell (its
     * front face, a modal double-faced card's back face, its Adventure, or face down for its costs); "you may cast": a
     * nonland card, or a land card with an Adventure or one that can be cast face down, which may then be cast only so.
     */
    private boolean permits(GameData gameData, ExileTopCardMayPlayThisTurnEffect exileEffect, Card card) {
        CardPredicate castFilter = exileEffect.castFilter();
        boolean payingItsCosts = !exileEffect.withoutPayingManaCost() && !exileEffect.forLife();
        if (castFilter == null) {
            return !exileEffect.castOnly() || CastingPermissionService.castPermissionReaches(card, payingItsCosts);
        }
        if (predicateEvaluationService.matchesCardPredicate(card, castFilter, null, gameData)) {
            return true;
        }
        if (payingItsCosts && card.getMorphCost() != null && predicateEvaluationService.matchesCardPredicate(
                CastingPermissionService.faceDownSpellCharacteristics(card), castFilter, null, gameData)) {
            return true;
        }
        Card backFace = card.getBackFaceCard();
        return backFace != null
                && (card.isModalDoubleFaced() || card.hasInsetSpell())
                && predicateEvaluationService.matchesCardPredicate(backFace, castFilter, null, gameData);
    }

    /** How long the permission lasts, as the log says it; "your" is the permission holder's. */
    private static String durationText(GameData gameData, UUID controllerId, Duration duration) {
        String controllerName = gameData.playerIdToName.get(controllerId);
        if (Duration.UNTIL_END_OF_TURN.equals(duration)) {
            return " this turn";
        } else if (Duration.UNTIL_YOUR_NEXT_END_STEP.equals(duration)) {
            return " until " + controllerName + "'s next end step";
        } else if (Duration.UNTIL_END_OF_YOUR_NEXT_TURN.equals(duration)) {
            return " until the end of " + controllerName + "'s next turn";
        } else if (Duration.UNTIL_YOUR_NEXT_TURN.equals(duration)) {
            return " until " + controllerName + "'s next turn";
        } else if (Duration.DURING_YOUR_NEXT_TURN.equals(duration)) {
            return " during " + controllerName + "'s next turn";
        } else if (Duration.UNTIL_CONTROLLERS_NEXT_UPKEEP.equals(duration)) {
            return " until " + controllerName + "'s next upkeep";
        } else if (Duration.PERMANENT.equals(duration)) {
            return " for as long as it remains exiled";
        }
        return "";
    }
}
