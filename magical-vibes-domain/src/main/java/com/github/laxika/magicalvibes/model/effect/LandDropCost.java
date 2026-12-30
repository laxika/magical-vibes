package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

public record LandDropCost() implements CostEffect {
    @Override
    public PaidWith paidWith() {
        return PaidWith.NOTHING;
    }
}
