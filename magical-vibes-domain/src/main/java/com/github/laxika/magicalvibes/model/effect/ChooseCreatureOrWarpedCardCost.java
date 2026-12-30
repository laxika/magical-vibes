package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

/**
 * Additional cast cost to choose a creature the caster controls or a warped creature card the
 * caster owns in exile.
 */
public record ChooseCreatureOrWarpedCardCost() implements CostEffect {
    @Override
    public PaidWith paidWith() {
        return PaidWith.NOTHING;
    }
}
