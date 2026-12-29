package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;

/** Marks a double-faced card whose back face can be cast from its owner's hand as an Omen spell. */
public record OmenCast() implements CastingOption {


    @Override
    public ManaCastingCost mana() {
        return null;
    }

    @Override
    public List<CostEffect> costs() {
        return List.of();
    }
}
