package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

/**
 * Activation cost that exiles a spell controlled by the activating player from the stack.
 * The no-argument form retains the original instant-or-sorcery-only behavior.
 */
public record ExileInstantOrSorcerySpellCost(boolean anySpell) implements CostEffect {

    public ExileInstantOrSorcerySpellCost() {
        this(false);
    }

    public static ExileInstantOrSorcerySpellCost anySpellCost() {
        return new ExileInstantOrSorcerySpellCost(true);
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.NOT_FOR_SPELLS;
    }
}
