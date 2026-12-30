package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

/**
 * "Exert this creature" as an activated ability's cost: its controller chooses to have the ability's source not
 * untap during their next untap step (CR 701.43a). A tapped or already exerted permanent can be exerted (CR 701.43b);
 * one that isn't on the battlefield can't (CR 701.43c).
 */
public record ExertSelfCost() implements CostEffect {
    @Override
    public PaidWith paidWith() {
        return PaidWith.NOTHING;
    }
}
