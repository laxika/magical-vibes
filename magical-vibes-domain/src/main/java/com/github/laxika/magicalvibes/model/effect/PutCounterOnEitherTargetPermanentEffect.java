package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;

import java.util.List;
import java.util.UUID;

/**
 * Puts one counter on one permanent its controller chooses at resolution: from the effect's two-target group, or from
 * {@code tokenIds}, the tokens an earlier instruction created ("on either of those tokens"), when that isn't
 * {@code null}.
 */
public record PutCounterOnEitherTargetPermanentEffect(CounterType counterType, List<UUID> tokenIds)
        implements CardEffect {

    public PutCounterOnEitherTargetPermanentEffect {
        tokenIds = tokenIds == null ? null : List.copyOf(tokenIds);
    }

    public PutCounterOnEitherTargetPermanentEffect(CounterType counterType) {
        this(counterType, null);
    }

    @Override
    public TargetSpec targetSpec() {
        return tokenIds != null ? TargetSpec.NONE : TargetSpec.benign(TargetPredicates.creature());
    }
}
