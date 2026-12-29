package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;

/**
 * Madness (CR 702.34): if you discard this card, discard it into exile instead of the graveyard.
 * When you do, a triggered ability lets you cast it for its madness cost or put it into your
 * graveyard. Casting ignores type-based timing (like Miracle).
 *
 * <p>The cost is declared on the card ({@code addCastingOption(new MadnessCast("{1}{B}"))});
 * Scryfall only supplies the {@link Keyword#MADNESS} presence flag.
 */
public record MadnessCast(ManaCastingCost mana, List<CostEffect> costs) implements CastingOption {

    /** Madness for {@code manaCost} and {@code costs}. */
    public MadnessCast(String manaCost, List<CostEffect> costs) {
        this(new ManaCastingCost(manaCost), costs);
    }

    public MadnessCast(String manaCost) {
        this(new ManaCastingCost(manaCost), List.of());
    }
}
