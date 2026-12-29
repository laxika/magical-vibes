package com.github.laxika.magicalvibes.model.effect;

/**
 * Cost paid by having each opponent of the payer gain {@code amount} life ("have each other player gain 5 life",
 * Skyshroud Cutter). It can be paid only while every one of them can gain life.
 */
public record EachOpponentGainsLifeCost(int amount) implements CostEffect {

    public EachOpponentGainsLifeCost {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be >= 0");
        }
    }
}
