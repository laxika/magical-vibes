package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;
import java.util.Objects;

/**
 * Cost effect that removes one or more allowed counters from any permanent the payer controls
 * ("unless you remove a counter from a permanent you control" — Chisei, Heart of Oceans).
 *
 * <p>Unlike {@link RemoveCounterFromControlledCreatureCost} this is not restricted to creatures
 * and can be restricted to one or more counter types. With the no-argument constructor, any
 * permanent carrying at least one allowed counter is a legal choice. When the chosen permanent
 * carries several allowed kinds of counters, the payer chooses the kind of each counter removed for an activated
 * ability's cost.
 *
 * <p>Used both as the payable side of a {@link UnlessPaysEffect} and as an activated-ability
 * cost. When used for an activated ability, the controller chooses one of their counter-bearing
 * permanents through the standard permanent-choice cost flow. {@code permanentFilter}, when
 * present, further restricts which permanents may pay the cost.
 */
public record RemoveCounterFromControlledPermanentCost(List<CounterType> allowedCounterTypes,
                                                        int count,
                                                        PermanentPredicate permanentPredicate,
                                                        boolean excludeSource) implements CostEffect {

    public RemoveCounterFromControlledPermanentCost() {
        this(List.of(CounterType.ANY), 1, null, false);
    }

    public RemoveCounterFromControlledPermanentCost(CounterType... allowedCounterTypes) {
        this(List.of(allowedCounterTypes), 1, null, false);
    }

    public RemoveCounterFromControlledPermanentCost(CounterType counterType, PermanentPredicate permanentFilter) {
        this(List.of(counterType), 1, permanentFilter, false);
    }

    public RemoveCounterFromControlledPermanentCost(int count, PermanentPredicate permanentPredicate,
                                                    boolean excludeSource) {
        this(List.of(CounterType.ANY), count, permanentPredicate, excludeSource);
    }

    /** "Remove N counters from among creatures you control": counters of any kinds. */
    public static RemoveCounterFromControlledPermanentCost fromAmongCreatures(int count) {
        return new RemoveCounterFromControlledPermanentCost(count, new PermanentIsCreaturePredicate(), false);
    }

    public RemoveCounterFromControlledPermanentCost {
        Objects.requireNonNull(allowedCounterTypes, "allowedCounterTypes");
        allowedCounterTypes = List.copyOf(allowedCounterTypes);
        if (count < 1) {
            throw new IllegalArgumentException("count must be positive");
        }
    }

    public boolean allows(CounterType counterType) {
        return allowedCounterTypes.contains(CounterType.ANY) || allowedCounterTypes.contains(counterType);
    }

    public PermanentPredicate permanentFilter() {
        return permanentPredicate;
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.permanents(CostAction.REMOVE_COUNTERS, "Remove counters", PaidWith.OPEN, Takes.ANY);
    }
}
