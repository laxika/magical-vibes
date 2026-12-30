package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.HandCardCost;
import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Pays a {@link HandCardCost}: the payer chooses cards from their hand that match the cost, and they are discarded,
 * exiled or put on top of the library ({@link HandCardCost#exilesPaidCards()},
 * {@link HandCardCost#putsPaidCardsOnTopOfLibrary()}). A same-name cost offers only cards whose name enough candidates
 * share; a cost that imprints remembers the last paid card on the source; a cost that tracks mana value gives the paid
 * cards' total mana value as X.
 *
 * <p>{@link #pay} pays the cards it is given and doesn't count them, so an activation whose cards are chosen one prompt
 * at a time pays each as it is chosen (inside one discard event its caller holds open).
 *
 * @param <C> the hand-card cost record
 */
public abstract class HandCardCostHandler<C extends HandCardCost> implements CostHandler<C> {

    protected final HandCardPaymentSupport support;

    protected HandCardCostHandler(HandCardPaymentSupport support) {
        this.support = support;
    }

    /** The hand cards that match {@code cost} on their own, before a same-name cost narrows them. */
    protected List<Card> eligible(CostContext context, C cost, int xValue) {
        GameData gameData = context.gameData();
        return support.handCards(context, cost.predicate()).stream()
                .filter(card -> !cost.manaValueEqualsX() || gameData.manaValueOf(card) == xValue)
                .filter(card -> cost.isEligible(gameData, context.payerId(), card))
                .toList();
    }

    private boolean discards(C cost) {
        return !cost.exilesPaidCards() && !cost.putsPaidCardsOnTopOfLibrary();
    }

    @Override
    public boolean canPay(CostContext context, C cost, int xValue) {
        if (discards(cost) && !support.canDiscard(context)) {
            return false;
        }
        return !cost.exactCount()
                || candidates(context, cost, xValue).handCards().size() >= cost.requiredCount(xValue);
    }

    /** A cost of cards with mana value X can be paid with an X one of those cards has. */
    @Override
    public boolean canPayWithSomeX(CostContext context, C cost) {
        return cost.manaValueEqualsX()
                ? support.handCards(context, cost.predicate()).stream()
                .mapToInt(card -> context.gameData().manaValueOf(card)).distinct()
                .anyMatch(x -> canPay(context, cost, x))
                : canPay(context, cost, 0);
    }

    @Override
    public int cardsTaken(C cost, int xValue) {
        return cost.exactCount() ? cost.requiredCount(xValue) : 0;
    }

    @Override
    public CostObjects candidates(CostContext context, C cost, int xValue) {
        List<Card> cards = eligible(context, cost, xValue);
        int required = cost.requiredCount(xValue);
        if (cost.sameName() && required > 1) {
            List<List<String>> names = cards.stream().map(CardNames::of).toList();
            cards = cards.stream()
                    .filter(card -> CardNames.oneNameGroup(required, List.of(CardNames.of(card)), names)).toList();
        }
        return CostObjects.handCards(cards);
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, C cost, int xValue) {
        CostObjects candidates = candidates(context, cost, xValue);
        String use = "to " + cost.payVerb() + (cost.exilesPaidCards() ? " from your hand" : "");
        int count = cost.requiredCount(xValue);
        return Optional.of(CostQuestion.exactly(count, candidates, cost.cardPhrase(count), use));
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, C cost, int xValue) {
        return canPay(context, cost, xValue) ? Optional.empty()
                : Optional.of(GameText.plain("Must " + cost.payVerb() + " a "
                + (cost.label() != null ? cost.label() + " " : "") + "card to activate ability"));
    }

    @Override
    public Optional<GameText> check(CostContext context, C cost, int xValue, CostObjects objects) {
        List<Card> cards = objects.handCards();
        int required = cost.requiredCount(xValue);
        if (cost.exactCount() && cards.size() != required) {
            return Optional.of(GameText.plain(mustPayMessage(context, cost, required)));
        }
        Set<Card> distinct = Collections.newSetFromMap(new IdentityHashMap<>());
        distinct.addAll(cards);
        if (distinct.size() != cards.size()) {
            return Optional.of(GameText.plain("Duplicate cards chosen to " + cost.payVerb()
                    + suffix(context)));
        }
        Set<Card> candidates = Collections.newSetFromMap(new IdentityHashMap<>());
        candidates.addAll(eligible(context, cost, xValue));
        if (!candidates.containsAll(cards) || (discards(cost) && !cards.isEmpty() && !support.canDiscard(context))) {
            return Optional.of(GameText.plain(mustPayMessage(context, cost, cost.exactCount() ? required : 1)));
        }
        if (cost.sameName() && cards.size() > 1
                && !CardNames.oneNameGroup(cards.size(), List.of(), cards.stream().map(CardNames::of).toList())) {
            return Optional.of(GameText.plain("The cards chosen to " + cost.payVerb() + " must share a name"
                    + suffix(context)));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, C cost, int xValue, CostObjects objects) {
        return paid(context, cost, move(context, cost, objects.handCards(), false));
    }

    /** Moves {@code cards} to where {@code cost} puts them. */
    protected List<Card> move(CostContext context, C cost, List<Card> cards, boolean atRandom) {
        if (cost.exilesPaidCards()) {
            return support.exile(context, cards);
        }
        if (cost.putsPaidCardsOnTopOfLibrary()) {
            return support.putOnTopOfLibrary(context, cards);
        }
        return support.discard(context, cards, atRandom);
    }

    /** The payment of {@code cards}: the last one imprinted on the source when the cost says so, their mana value X. */
    protected PaidCost paid(CostContext context, C cost, List<Card> cards) {
        if (cost.imprintOnSource() && context.source() != null && !cards.isEmpty()) {
            context.gameData().setImprintedCard(context.source(), cards.getLast());
        }
        Integer x = cost.trackManaValue()
                ? cards.stream().mapToInt(card -> context.gameData().manaValueOf(card)).sum()
                : null;
        return new PaidCost(cards, List.of(), x);
    }

    /** "Must discard a land card to cast S." / "Must exile 2 cards." */
    protected static String mustPayMessage(CostContext context, HandCardCost cost, int count) {
        String label = cost.label() != null ? cost.label() + " " : "";
        String what = count == 1 && cost.count() == 1 ? cost.cardPhrase()
                : count == 1 ? "a " + label + "card" : count + " " + label + "cards";
        return "Must " + cost.payVerb() + " " + what + suffix(context);
    }

    /** " to cast S" for a spell's cost, nothing otherwise. */
    protected static String suffix(CostContext context) {
        return context.purpose() == CostPurpose.SPELL_CAST && context.source() != null
                ? " to cast " + context.source().getName() : "";
    }
}
