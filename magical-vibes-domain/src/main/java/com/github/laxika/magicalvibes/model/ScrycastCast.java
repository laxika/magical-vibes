package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;

/** Scrycast: cast this card for its alternate cost while scrying. */
public record ScrycastCast(ManaCastingCost mana, List<CostEffect> costs) implements CastingOption {

    public ScrycastCast(String manaCost) {
        this(new ManaCastingCost(manaCost), List.of());
    }
}
