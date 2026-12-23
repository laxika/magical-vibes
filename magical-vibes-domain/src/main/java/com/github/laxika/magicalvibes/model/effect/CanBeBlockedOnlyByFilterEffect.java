package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Static evasion restriction on attackers.
 * This creature can be blocked only by blockers that match the provided blocker filter.
 */
public record CanBeBlockedOnlyByFilterEffect(PermanentPredicate blockerPredicate,
                                             @RulesTextLabel String allowedBlockersDescription)
        implements BlockabilityRestrictionEffect {

    @Override
    public PermanentPredicate blockableOnlyBy() {
        return blockerPredicate;
    }

    @Override
    public String blockableOnlyByDescription() {
        return allowedBlockersDescription;
    }
}
