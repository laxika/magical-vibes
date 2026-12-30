package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

/**
 * Additional cast cost that requires the caster to choose a creature type.
 * The choice itself consumes no resource and is carried by the spell's stack entry.
 */
public record ChooseCreatureTypeCost() implements CostEffect {
    @Override
    public PaidWith paidWith() {
        return PaidWith.NOTHING;
    }
}
