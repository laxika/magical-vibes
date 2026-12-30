package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

public record ExileSelfCost(boolean trackWithSource) implements CostEffect {

    public ExileSelfCost() {
        this(false);
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.NOTHING;
    }
}
