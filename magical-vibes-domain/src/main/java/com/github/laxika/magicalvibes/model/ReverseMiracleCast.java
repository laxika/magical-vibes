package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;

/** An alternate cost that lets the card be cast from the bottom of its owner's library. */
public record ReverseMiracleCast(ManaCastingCost mana, List<CostEffect> costs) implements CastingOption {

    public ReverseMiracleCast(String manaCost) {
        this(new ManaCastingCost(manaCost), List.of());
    }
}
