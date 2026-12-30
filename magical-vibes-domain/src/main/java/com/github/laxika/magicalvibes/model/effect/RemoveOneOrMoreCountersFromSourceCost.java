package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PaidWith;

/**
 * Activation cost that removes a player-chosen positive number of counters of the given type
 * from the source permanent. The chosen number is carried by the activation's xValue.
 */
public record RemoveOneOrMoreCountersFromSourceCost(CounterType counterType) implements CostEffect {
    @Override
    public PaidWith paidWith() {
        return PaidWith.NOT_FOR_SPELLS;
    }
}
