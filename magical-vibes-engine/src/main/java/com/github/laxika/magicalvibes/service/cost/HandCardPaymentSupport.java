package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.EnterBattlefieldOnDiscardEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * The payment actions of the costs paid with cards from the payer's hand, shared by their {@link CostHandler}s: which
 * hand cards could pay, and discarding, exiling or putting them on top of the library.
 *
 * <p>A discard paid as a cost is one discard event for all its cards, so a "whenever you discard one or more cards"
 * ability triggers once (CR 603.2c): {@link #discard} opens it unless its caller already has one open for the payer
 * (an activation whose cards are chosen one prompt at a time keeps one open across its prompts). A cost is not an
 * effect, so Library of Leng's "if an effect causes you to discard" never applies; madness does. A discard a resolving
 * spell or ability of an opponent asks for is caused by that opponent (CR 118.12a), so a card that enters the
 * battlefield when an opponent causes its discard (Obstinate Baloth) does so.
 */
@Component
public class HandCardPaymentSupport {

    private final GraveyardService graveyardService;
    private final ExileService exileService;
    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameQueryService gameQueryService;
    private final BattlefieldEntryService battlefieldEntryService;

    public HandCardPaymentSupport(GraveyardService graveyardService, ExileService exileService,
                                  GameLogService gameLogService, PredicateEvaluationService predicateEvaluationService,
                                  GameQueryService gameQueryService,
                                  @Lazy BattlefieldEntryService battlefieldEntryService) {
        this.graveyardService = graveyardService;
        this.exileService = exileService;
        this.gameLogService = gameLogService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.gameQueryService = gameQueryService;
        this.battlefieldEntryService = battlefieldEntryService;
    }

    /**
     * A support that answers which hand cards could pay a cost ({@link #handCards}, {@link #canDiscard}) but can't pay
     * one, for a service built outside Spring that only asks (an isolated {@code AdditionalSpellCostService}).
     */
    public static HandCardPaymentSupport forQueries(PredicateEvaluationService predicateEvaluationService,
                                                    GameQueryService gameQueryService) {
        return new HandCardPaymentSupport(null, null, null, predicateEvaluationService, gameQueryService, null);
    }

    /**
     * The hand-card cost handlers over a {@link #forQueries} support: they answer {@code canPay}, {@code candidates}
     * and {@code validate}, and can't pay.
     */
    public static CostHandlerRegistry queryHandlers(PredicateEvaluationService predicateEvaluationService,
                                                    GameQueryService gameQueryService) {
        return handlers(forQueries(predicateEvaluationService, gameQueryService));
    }

    /** A registry of the hand-card cost handlers over {@code support}, for a service built outside Spring. */
    public static CostHandlerRegistry handlers(HandCardPaymentSupport support) {
        return new CostHandlerRegistry(List.of(new DiscardCardTypeCostHandler(support),
                new DiscardXCardsCostHandler(support), new ExileCardFromHandCostHandler(support),
                new PutCardFromHandOnTopOfLibraryCostHandler(support), new DiscardLastDrawnCardCostHandler(support),
                new DiscardRandomCardCostHandler(support), new DiscardHandCostHandler(support)));
    }

    /**
     * The payer's hand cards that could pay a cost, in hand order: never the spell being cast (it leaves the hand
     * before its costs are paid, CR 601.2a), and only those matching {@code predicate} ({@code null}: any card).
     */
    public List<Card> handCards(CostContext context, CardPredicate predicate) {
        List<Card> hand = context.gameData().playerHands.getOrDefault(context.payerId(), List.of());
        UUID castCardId = context.purpose() == CostPurpose.SPELL_CAST && context.source() != null
                ? context.source().getId() : null;
        List<Card> cards = new ArrayList<>();
        for (Card card : hand) {
            if (castCardId != null && castCardId.equals(card.getId())) {
                continue;
            }
            if (predicate == null || predicateEvaluationService.matchesCardPredicate(
                    card, predicate, null, context.gameData(), context.payerId())) {
                cards.add(card);
            }
        }
        return cards;
    }

    /**
     * Whether a discard the context asks for could be made: a player whose opponent's spells and abilities can't make
     * them discard can't take an option to discard that such a spell or ability gives them (Tamiyo, Collector of Tales'
     * ruling). Always true for a cast or an activation.
     */
    public boolean canDiscard(CostContext context) {
        return !context.causedByOpponent()
                || gameQueryService.canEffectCauseDiscard(context.gameData(), context.payerId(),
                context.causeControllerId());
    }

    /**
     * Discards {@code cards} from the payer's hand as one discard event and logs each ("P discards C[ at random] to
     * cast S."). Returns the cards discarded.
     */
    public List<Card> discard(CostContext context, List<Card> cards, boolean atRandom) {
        return discard(context, cards, line -> context.endLogLine(line.text(atRandom ? " at random" : "")));
    }

    /**
     * As {@link #discard(CostContext, List, boolean)}, each card's log line ("P discards C") ended by {@code logEnd}, for
     * a cost whose line names what it pays for in its own words ("to jump-start S.", "as a buyback cost for S.").
     */
    public List<Card> discard(CostContext context, List<Card> cards, UnaryOperator<GameLog.Builder> logEnd) {
        if (cards.isEmpty()) {
            return List.of();
        }
        GameData gameData = context.gameData();
        boolean opensEvent = gameData.discardEventPlayerId == null;
        if (opensEvent) {
            gameData.beginDiscardEvent(context.payerId());
        }
        try {
            for (Card card : cards) {
                if (discardOne(context, card)) {
                    continue;
                }
                gameLogService.append(gameData, logEnd.apply(GameLog.builder()
                        .text(context.payer().getUsername() + " discards ")
                        .card(card)).build());
            }
        } finally {
            if (opensEvent) {
                gameData.finishDiscardEvent();
            }
        }
        return List.copyOf(cards);
    }

    /**
     * Discards the payer's whole hand (but the spell being cast) as one discard event, logged as one line with the
     * number of cards; an empty hand discards nothing and logs nothing. Returns the cards discarded.
     */
    public List<Card> discardHand(CostContext context) {
        GameData gameData = context.gameData();
        List<Card> cards = handCards(context, null);
        if (cards.isEmpty()) {
            return List.of();
        }
        boolean opensEvent = gameData.discardEventPlayerId == null;
        if (opensEvent) {
            gameData.beginDiscardEvent(context.payerId());
        }
        try {
            for (Card card : cards) {
                discardOne(context, card);
            }
        } finally {
            if (opensEvent) {
                gameData.finishDiscardEvent();
            }
        }
        gameLogService.append(gameData, context.endLogLine(GameLog.builder()
                .text(context.payer().getUsername() + " discards their hand (" + cards.size() + " card"
                        + (cards.size() != 1 ? "s" : "") + ")")).build());
        return cards;
    }

    /** Discards {@code card}; true when it entered the battlefield instead (and that was logged). */
    private boolean discardOne(CostContext context, Card card) {
        GameData gameData = context.gameData();
        UUID payerId = context.payerId();
        removeFromHand(gameData, payerId, card);
        gameData.discardCausedByOpponent = context.causedByOpponent();
        if (context.causedByOpponent() && card.getStaticEffects(Zone.HAND).stream()
                .anyMatch(EnterBattlefieldOnDiscardEffect.class::isInstance)) {
            battlefieldEntryService.putPermanentOntoBattlefieldFromOpponentDiscard(gameData, payerId,
                    new Permanent(card));
            gameLogService.append(gameData, GameLog.textCardText(context.payer().getUsername() + " discards ",
                    card, " — it enters the battlefield instead."));
            gameData.discarded(payerId, card);
            if (card.hasType(CardType.CREATURE)) {
                battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, payerId, card, null, false);
            }
            return true;
        }
        graveyardService.discardCard(gameData, payerId, card, false);
        gameData.discarded(payerId, card);
        return false;
    }

    /** Exiles {@code cards} from the payer's hand and logs each ("P exiles C from their hand to cast S."). */
    public List<Card> exile(CostContext context, List<Card> cards) {
        GameData gameData = context.gameData();
        for (Card card : cards) {
            removeFromHand(gameData, context.payerId(), card);
            exileService.exileCard(gameData, context.payerId(), card);
            gameLogService.append(gameData, context.endLogLine(GameLog.builder()
                    .text(context.payer().getUsername() + " exiles ")
                    .card(card)
                    .text(" from their hand")).build());
        }
        return List.copyOf(cards);
    }

    /** Puts {@code cards} from the payer's hand on top of their library, the last one on top, and logs each. */
    public List<Card> putOnTopOfLibrary(CostContext context, List<Card> cards) {
        GameData gameData = context.gameData();
        for (Card card : cards) {
            removeFromHand(gameData, context.payerId(), card);
            gameData.playerDecks.get(context.payerId()).addFirst(card);
            gameLogService.append(gameData, context.endLogLine(GameLog.builder()
                    .text(context.payer().getUsername() + " puts ")
                    .card(card)
                    .text(" on top of their library")).build());
        }
        return List.copyOf(cards);
    }

    private static void removeFromHand(GameData gameData, UUID payerId, Card card) {
        List<Card> hand = gameData.playerHands.get(payerId);
        if (hand == null || !hand.remove(card)) {
            throw new IllegalStateException(card.getName() + " is not in the paying player's hand");
        }
    }
}
