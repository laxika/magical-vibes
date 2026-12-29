package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;

/**
 * Jump-start: cast this spell from the graveyard by discarding a card in addition to paying its
 * other costs, then exile it.
 */
public record JumpStartCast() implements CastingOption {


    @Override
    public ManaCastingCost mana() {
        return null;
    }

    @Override
    public List<CostEffect> costs() {
        return List.of();
    }
}
