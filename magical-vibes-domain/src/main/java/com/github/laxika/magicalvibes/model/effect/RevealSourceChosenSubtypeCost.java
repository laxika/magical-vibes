package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

/** Reveals the source's secretly chosen creature type while paying activation costs. */
public record RevealSourceChosenSubtypeCost() implements CostEffect {
    @Override
    public PaidWith paidWith() {
        return PaidWith.NOTHING;
    }
}
