package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

/** A forced cost paid by flipping a fixed number of coins. */
public record FlipCoinsCost(int count) implements CostEffect {

    public FlipCoinsCost {
        if (count <= 0) {
            throw new IllegalArgumentException("count must be positive");
        }
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.NOTHING;
    }
}
