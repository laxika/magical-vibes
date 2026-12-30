package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

/** Cost that lets the ability controller choose an Equipment attached to the source and unattach it. */
public record UnattachEquipmentFromSourceCost() implements CostEffect {
    @Override
    public PaidWith paidWith() {
        return PaidWith.NOT_FOR_SPELLS;
    }
}
