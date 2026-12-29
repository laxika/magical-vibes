package com.github.laxika.magicalvibes.model;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * How the cards or permanents a cost of a cast takes make the mana it pays less: those exiled for delve (CR 702.66a),
 * or exiled from a hand or graveyard or sacrificed for a cost that says so.
 *
 * @param manaDue         the mana the cast takes with none of the cards named
 * @param genericPerCard  the generic mana each card named takes off it
 * @param namedPermanents the permanents the cast names for its other costs, whose mana it may not have
 */
public record CardCostReduction(ManaDue manaDue, int genericPerCard, Set<UUID> namedPermanents) {

    public CardCostReduction {
        Objects.requireNonNull(manaDue, "manaDue");
        namedPermanents = Set.copyOf(namedPermanents);
    }

    /** The mana the cast takes once {@code cards} cards are named. */
    public ManaDue dueWith(int cards) {
        return new ManaDue(manaDue.manaCost(), manaDue.containsX(), manaDue.additionalGeneric() - cards * genericPerCard,
                manaDue.paidFor(), manaDue.permissions());
    }
}
