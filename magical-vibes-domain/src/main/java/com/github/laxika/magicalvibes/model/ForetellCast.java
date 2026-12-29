package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;

/**
 * Foretell: exile this card face down from hand by paying the special action cost, then cast it
 * from exile on a later turn for its foretell cost.
 */
public record ForetellCast(ManaCastingCost mana, List<CostEffect> costs) implements CastingOption {

    public ForetellCast(String manaCost) {
        this(new ManaCastingCost(manaCost), List.of());
    }
}
