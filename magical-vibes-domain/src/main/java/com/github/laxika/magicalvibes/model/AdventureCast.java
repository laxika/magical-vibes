package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;

/** Marks a double-faced card whose back face can be cast from its owner's hand as an Adventure. */
public record AdventureCast(ManaCastingCost mana, List<CostEffect> costs) implements CastingOption {

    public AdventureCast() {
        this(null, List.of());
    }

    public AdventureCast(String manaCost) {
        this(new ManaCastingCost(manaCost), List.of());
    }
}
