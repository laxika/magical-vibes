package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

/**
 * An activated-ability cost that reveals the controller's entire hand.
 */
public record RevealHandCost() implements CostEffect {
    @Override
    public PaidWith paidWith() {
        return PaidWith.NOTHING;
    }
}
