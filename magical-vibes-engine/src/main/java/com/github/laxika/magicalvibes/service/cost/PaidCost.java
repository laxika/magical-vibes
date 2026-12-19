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
 */
public record PaidCost(List<Card> cards, List<UUID> permanentIds, Integer xValue) {

    public static final PaidCost NOTHING = new PaidCost(List.of(), List.of(), null);

    public PaidCost {
        cards = cards == null ? List.of() : List.copyOf(cards);
        permanentIds = permanentIds == null ? List.of() : List.copyOf(permanentIds);
    }

    /** A payment that moved {@code cards} and gives no X. */
    public static PaidCost ofCards(List<Card> cards) {
        return new PaidCost(cards, List.of(), null);
    }

    /** The last card the payment moved, or {@code null} when it moved none. */
    public Card lastCard() {
        return cards.isEmpty() ? null : cards.getLast();
    }
}
