package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

/**
 * An activated-ability cost that removes one time counter from a permanent the player controls
 * or a suspended card they own.
 */
public record RemoveTimeCounterFromPermanentOrSuspendedCardCost() implements CostEffect {
    @Override
    public PaidWith paidWith() {
        return PaidWith.NOT_FOR_SPELLS;
    }
}
