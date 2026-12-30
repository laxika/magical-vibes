package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

/** Cost for the Saddle keyword ability on Mounts. */
public record SaddleCost(int requiredPower) implements PowerBasedTapCost {

    @Override
    public String paymentNoun() {
        return "saddle";
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.NOT_FOR_SPELLS;
    }
}
