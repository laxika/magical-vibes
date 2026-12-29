package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;

/**
 * Flashforward: cast this card from exile for its flashforward cost, then put it on the bottom
 * of its owner's library.
 */
public record FlashforwardCast(ManaCastingCost mana, List<CostEffect> costs) implements CastingOption {

    public FlashforwardCast(String manaCost) {
        this(new ManaCastingCost(manaCost), List.of());
    }

    public FlashforwardCast {
        costs = costs == null ? List.of() : List.copyOf(costs);
    }
}
