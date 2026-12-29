package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;

/**
 * Cast this spell from the graveyard for its harmonize mana cost. The cast may
 * additionally tap one untapped creature controlled by the caster to reduce
 * the generic part of that cost by the creature's power.
 */
public record HarmonizeCast(ManaCastingCost mana, List<CostEffect> costs) implements CastingOption {

    public HarmonizeCast(String manaCost) {
        this(new ManaCastingCost(manaCost), List.of());
    }
}
