package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PaidWith;

/**
 * Cost: put {@code count} counters of {@code counterType} on the source permanent ("Put a -1/-1 counter on this
 * creature: …" — Devoted Druid; "Put a -0/-1 counter on this creature: Add {G}." — Wall of Roots; "Put a verse counter
 * on Yisan: …"). As an activation cost it is paid as the ability is activated, after the counter replacements that
 * apply (CR 614.1); a source that can't have those counters can't pay it (CR 118.3). As the ransom of an
 * {@link UnlessPaysEffect} (cumulative upkeep's "put an age-type counter on this") the payer puts them on the source as
 * the effect resolves.
 *
 * @param counterType the kind of counter put on the source
 * @param count       how many counters are put on it
 */
public record PutCounterOnSourceCost(CounterType counterType, int count) implements CostEffect {

    /** "Put a [counterType] counter on this [permanent]". */
    public PutCounterOnSourceCost(CounterType counterType) {
        this(counterType, 1);
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.NOTHING;
    }
}
