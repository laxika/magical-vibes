package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.CounterType;
import java.util.Objects;

/**
 * A permanent counters of {@code counterType} can be put on now: none under a "can't have counters put on it"
 * restriction, nor, for +1/+1 or -1/-1 counters, one that can't have counters of that kind. The candidates of a
 * choice whose chosen permanents then get those counters ({@code PutCountersEffect} over {@code thisWay(CHOOSE)}), so
 * a player can't choose one the counters couldn't be put on (CR 608.2d): "each opponent blights 1" (CR 701.68a) is each
 * opponent choosing a creature they control that can have a -1/-1 counter (High Perfect Morcant).
 *
 * @param counterType the kind of counter that would be put
 */
public record PermanentCanHaveCountersPredicate(CounterType counterType) implements PermanentStatePredicate {

    public PermanentCanHaveCountersPredicate {
        Objects.requireNonNull(counterType, "counterType");
    }
}
