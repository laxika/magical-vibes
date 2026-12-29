package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;

/**
 * Disturb (CR 702.146): cast this double-faced card transformed from the graveyard for its
 * disturb cost. The resulting permanent enters with its back face up. Exile-if-to-graveyard
 * is printed on the back face as {@code ExileInsteadOfGraveyardReplacementEffect}.
 */
public record DisturbCast(ManaCastingCost mana, List<CostEffect> costs) implements CastingOption {

    public DisturbCast(String manaCost) {
        this(new ManaCastingCost(manaCost), List.of());
    }
}
