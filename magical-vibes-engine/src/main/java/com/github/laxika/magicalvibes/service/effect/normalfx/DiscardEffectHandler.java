package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DiscardFollowUp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PlayersAsked;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves the whole discard family via {@link DiscardEffect}: {@link SubjectResolutionService} names who discards
 * and {@code random} chooses between chosen and random discard. One player discards directly; several players choose in
 * turn order from the active player, the cards staying in their hands, and then discard them all at once (CR 101.4),
 * while random discards run inline in that order. The players still to choose and the cards the others chose are the
 * entry's {@link PlayersAsked}, so the effect is resolved again after each choice. The {@code discardCausedByOpponent}
 * flag, read by discard-punisher triggers (e.g. Raider's Wake), is {@code true} for each discarding player other than
 * the controller. A card {@code filter} limits the cards each player may choose to those matching it. An amount
 * evaluated per player ({@link DiscardEffect#amountPerPlayer()}) is read for each player as their choice comes.
 */
@Component
@RequiredArgsConstructor
public class DiscardEffectHandler implements NormalEffectHandlerBean {

    private final PlayerInteractionSupport playerInteractionSupport;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final com.github.laxika.magicalvibes.service.input.PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DiscardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        // "[A player] may discard a card. If they do, ..." (CR 118.12): the discard a later "if they do / can't" reads,
        // and the one of "you may discard a card. If you don't, ...", "... unless you discard a card" (CR 118.12a), is
        // a cost paid as this resolves, not an effect, so Library of Leng's replacement doesn't apply to it (its
        // ruling). A discard asked with a prompt keeps the mark until its chosen discards end.
        boolean paidAsCost = readByLaterIfTheyDo(entry) || isChosenOverElse(entry, effect);
        if (paidAsCost) {
            gameData.discardPaidAsCost = true;
        }
        try {
            discard(gameData, entry, (DiscardEffect) effect);
        } finally {
            if (paidAsCost && !gameData.interaction.isAwaitingInput()) {
                gameData.discardPaidAsCost = false;
            }
        }
    }

    /**
     * Whether a later step of {@code entry}'s resolution is conditioned on whether this discard happened ("If you
     * do", "If that player can't"), with no filter on the cards discarded or the players who discarded: "each player
     * discards a card. If you discarded a card this way" doesn't make the other players' discards a cost.
     */
    private static boolean readByLaterIfTheyDo(StackEntry entry) {
        List<CardEffect> effects = entry.getEffectsToResolve();
        for (int i = entry.getResolvingEffectIndex() + 1; i >= 1 && i < effects.size(); i++) {
            if (effects.get(i) instanceof ConditionalEffect conditional && readsWhetherDiscarded(conditional.condition())) {
                return true;
            }
            if (effects.get(i) instanceof DiscardEffect) {
                return false;
            }
        }
        return false;
    }

    /**
     * Whether {@code discard} is what the player chose to do in the "you may" with an "if you don't" that
     * {@code entry} is resolving.
     */
    private static boolean isChosenOverElse(StackEntry entry, CardEffect discard) {
        int resolving = entry.getResolvingEffectIndex();
        List<CardEffect> effects = entry.getEffectsToResolve();
        return resolving >= 0 && resolving < effects.size() && effects.get(resolving) instanceof MayEffect may
                && may.elseEffect() != null && may.wrapped() == discard;
    }

    private static boolean readsWhetherDiscarded(Condition condition) {
        if (condition instanceof NotCondition not) {
            return readsWhetherDiscarded(not.inner());
        }
        return condition instanceof HappenedThisWay happened && happened.kind() == StepKind.DISCARD
                && happened.minimum() == 1 && happened.filter() == null && happened.cardFilter() == null
                && happened.player() == null;
    }

    private void discard(GameData gameData, StackEntry entry, DiscardEffect e) {
        PlayersAsked asked = entry.playersAsked(entry.getResolvingEffectIndex());
        if (asked == null) {
            // A new discard step (not a rerun after one player's choice): every card discarded from here on, as this
            // resolves or as its discard prompts are answered, is added to the step's result (GameData.discarded).
            entry.recordStep(StepKind.DISCARD, StepOutcome.NONE);
        }

        // Clear the last-discarded snapshot so a trailing LastDiscardedCardManaValue on the same
        // spell reads this discard only, and stays 0 when nothing is discarded (empty hand).
        gameData.lastDiscardedCardManaValue = 0;
        gameData.greatestDiscardedCardManaValue = 0;

        // Source-relative amounts (e.g. CountersOnSource for Shrine of Limitless Power) use the
        // live source permanent when still on the battlefield, else the last-known snapshot
        // (sacrificed as an activation cost). X-based amounts (Mind Shatter) read xValue.
        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        AmountContext context = AmountContext.forStackEntry(entry, source);
        int amount = amountEvaluationService.evaluate(gameData, e.amount(), context);

        PlayerSubject subject = e.player();
        List<UUID> players = subjectResolutionService.players(gameData, entry, e, subject);
        if (asked != null || subject instanceof PlayerSubject.Each || players.size() > 1) {
            resolveSeveralPlayers(gameData, entry, e, context, amount, players, asked);
        } else if (!players.isEmpty()) {
            resolveSinglePlayer(gameData, entry, e,
                    amountFor(gameData, e, context, amount, players.getFirst()), players.getFirst());
        }
    }

    /** How many cards {@code playerId} discards: the one amount, or the amount evaluated for that player. */
    private int amountFor(GameData gameData, DiscardEffect e, AmountContext context, int amount, UUID playerId) {
        return e.amountPerPlayer()
                ? amountEvaluationService.evaluate(gameData, e.amount(), context.withControllerId(playerId))
                : amount;
    }

    private void resolveSinglePlayer(GameData gameData, StackEntry entry, DiscardEffect e, int amount,
                                     UUID playerId) {
        gameData.discardCausedByOpponent = !playerId.equals(entry.getControllerId());

        if (amount <= 0) {
            String playerName = gameData.playerIdToName.get(playerId);
            gameLogService.append(gameData, GameLog.text(playerName + " discards 0 cards."));
            return;
        }

        if (e.random()) {
            playerInteractionSupport.resolveRandomDiscardCards(gameData, playerId,
                    FaceDownVisibility.ref(gameData, entry).renderPublic(), amount);
        } else if (e.filter() != null) {
            playerInteractionSupport.resolveDiscardCards(gameData, playerId, amount,
                    matchingIndices(gameData, entry, e, playerId));
        } else if (e.onlyCardsDrawnThisResolution()) {
            // "Discard one of them" is not performed on a card a replacement drew (CR 614.11b).
            List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
            List<Integer> validIndices = new ArrayList<>();
            for (int i = 0; i < hand.size(); i++) {
                if (entry.getUnreplacedDrawnCardIdsThisResolution().contains(hand.get(i).getId())) {
                    validIndices.add(i);
                }
            }
            playerInteractionSupport.resolveDiscardCards(gameData, playerId, amount, validIndices);
        } else if (e.stopAfterDiscardingPredicate() != null) {
            playerInteractionSupport.resolveDiscardCards(gameData, playerId, amount,
                    DiscardFollowUp.NONE, e.stopAfterDiscardingPredicate());
        } else {
            playerInteractionSupport.resolveDiscardCards(gameData, playerId, amount,
                    DiscardFollowUp.NONE, e.stopAfterDiscardingType());
        }
    }

    /**
     * Several players discard: random discards run inline in APNAP order; chosen discards are chosen by every player in
     * APNAP order first and then discarded together (CR 101.4). {@code asked} is where the choices stand when the effect
     * is resolved again after one of them, so the players are fixed on the first run.
     */
    private void resolveSeveralPlayers(GameData gameData, StackEntry entry, DiscardEffect e, AmountContext context,
                                       int amount, List<UUID> players, PlayersAsked asked) {
        UUID controllerId = entry.getControllerId();
        List<UUID> inTurnOrder = SubjectResolutionService.apnapOrder(gameData).stream()
                .filter(players::contains)
                .toList();

        if (e.random()) {
            String sourceName = FaceDownVisibility.ref(gameData, entry).renderPublic();
            for (UUID playerId : inTurnOrder) {
                gameData.discardCausedByOpponent = !playerId.equals(controllerId);
                playerInteractionSupport.resolveRandomDiscardCards(gameData, playerId, sourceName,
                        amountFor(gameData, e, context, amount, playerId));
            }
            return;
        }

        PlayersAsked state = asked == null
                ? PlayersAsked.asking(entry.getResolvingEffectIndex(), inTurnOrder)
                : asked.among(gameData.playerIds);
        for (; state.current() != null; state = state.skipped()) {
            UUID playerId = state.current();
            // Each player's amount is read as their choice comes; no card leaves a hand before the last choice.
            List<Integer> choosable = matchingIndices(gameData, entry, e, playerId);
            int count = Math.min(amountFor(gameData, e, context, amount, playerId), choosable.size());
            if (choosable.isEmpty()) {
                gameLogService.append(gameData, GameLog.text(
                        gameData.playerIdToName.get(playerId) + " has no cards to discard."));
            }
            if (count > 0 && (playerId.equals(controllerId)
                    || !gameQueryService.isDiscardPrevented(gameData, playerId))) {
                entry.setProgress(state);
                playerInputService.beginDiscardChoice(gameData, playerId, choosable,
                        count == 1 ? "Choose a card to discard." : "Choose cards to discard.", count,
                        DiscardFollowUp.naming(List.of()));
                return;
            }
        }
        // The choices are over before the discards, which may ask questions of their own.
        entry.endProgress(entry.getResolvingEffectIndex());
        gameData.rerunCurrentEffectAfterInteraction = false;
        playerInteractionSupport.discardChosenCards(gameData, state, controllerId);
    }

    /** The indices of the cards in {@code playerId}'s hand that match the discard's card filter, every card without one. */
    private List<Integer> matchingIndices(GameData gameData, StackEntry entry, DiscardEffect e, UUID playerId) {
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        UUID sourceCardId = entry.getCard() == null ? null : entry.getCard().getId();
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            if (e.filter() == null || predicateEvaluationService.matchesCardPredicate(hand.get(i), e.filter(), sourceCardId,
                    gameData, entry.getControllerId())) {
                indices.add(i);
            }
        }
        return indices;
    }
}
