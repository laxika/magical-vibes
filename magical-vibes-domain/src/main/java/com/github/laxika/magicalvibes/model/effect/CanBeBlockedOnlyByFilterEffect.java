package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.function.UnaryOperator;

/**
 * This creature can be blocked only by blockers that match the provided blocker filter: a static ability, or a rule
 * floated on the creature ({@link ApplyRuleToPermanentEffect}: "target creature can't be blocked this turn except by
 * Walls", Joven's Tools).
 */
public record CanBeBlockedOnlyByFilterEffect(PermanentPredicate blockerPredicate,
                                             @RulesTextLabel String allowedBlockersDescription)
        implements BlockabilityRestrictionEffect, PermanentFiltersFixedWhenFloatedEffect {

    @Override
    public CanBeBlockedOnlyByFilterEffect withFiltersFixed(UnaryOperator<PermanentPredicate> fix) {
        return new CanBeBlockedOnlyByFilterEffect(fix.apply(blockerPredicate), allowedBlockersDescription);
    }

    @Override
    public PermanentPredicate blockableOnlyBy() {
        return blockerPredicate;
    }

    @Override
    public String blockableOnlyByDescription() {
        return allowedBlockersDescription;
    }
}
