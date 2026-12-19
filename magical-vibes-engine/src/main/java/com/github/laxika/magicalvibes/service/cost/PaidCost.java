package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;

import java.util.List;
import java.util.UUID;

/**
 * What paying a cost gave up, for the spell or ability that paid it to remember (CR 608.2h: "the discarded card", "the
 * sacrificed creature", an X read from the payment).
 *
 * @param cards        the cards the payment moved, in the order it moved them
 * @param permanentIds the permanents the payment used (sacrificed, tapped, returned, given counters)
 * @param xValue       the value the cost gives the spell or ability's X ("X is the discarded card's mana value"), or
 *                     {@code null} when the cost gives none
 * @param sacrificed   the permanents a sacrifice cost chose, as each was just before they were sacrificed, in the
 *                     order chosen; empty for any other cost
 */
public record PaidCost(List<Card> cards, List<UUID> permanentIds, Integer xValue, List<SacrificedPermanent> sacrificed) {

    public static final PaidCost NOTHING = new PaidCost(List.of(), List.of(), null);

    public PaidCost {
        cards = cards == null ? List.of() : List.copyOf(cards);
        permanentIds = permanentIds == null ? List.of() : List.copyOf(permanentIds);
        sacrificed = sacrificed == null ? List.of() : List.copyOf(sacrificed);
    }

    /** A payment that sacrificed nothing. */
    public PaidCost(List<Card> cards, List<UUID> permanentIds, Integer xValue) {
        this(cards, permanentIds, xValue, List.of());
    }

    /** A payment that moved {@code cards} and gives no X. */
    public static PaidCost ofCards(List<Card> cards) {
        return new PaidCost(cards, List.of(), null);
    }

    /** This payment, giving {@code x} as the X. */
    public PaidCost withXValue(Integer x) {
        return new PaidCost(cards, permanentIds, x, sacrificed);
    }

    /** The last card the payment moved, or {@code null} when it moved none. */
    public Card lastCard() {
        return cards.isEmpty() ? null : cards.getLast();
    }

    /** The first permanent a sacrifice cost chose, or {@code null} when it chose none. */
    public SacrificedPermanent firstSacrificed() {
        return sacrificed.isEmpty() ? null : sacrificed.getFirst();
    }
}
