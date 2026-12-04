package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.CounterType;

/**
 * The number of counters of the given type on the stack entry's target permanent; a {@code null}
 * counter type counts counters of every kind ("the number of counters on it").
 * A target an earlier step of the resolution removed is read as it last existed on the battlefield (CR 608.2h: "exile
 * target creature. You gain life equal to the number of counters on it"); otherwise it evaluates to 0 when there is no
 * target or the permanent is no longer on the battlefield.
 */
public record CountersOnTargetPermanent(CounterType counterType) implements DynamicAmount {
}
