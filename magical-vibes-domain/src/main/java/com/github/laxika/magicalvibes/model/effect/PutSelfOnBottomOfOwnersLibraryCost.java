package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

/**
 * Put this permanent on the bottom of its owner's library as an activation cost.
 */
public record PutSelfOnBottomOfOwnersLibraryCost() implements CostEffect {

    @Override
    public boolean consumesSourcePermanent() {
        return true;
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.NOTHING;
    }
}
