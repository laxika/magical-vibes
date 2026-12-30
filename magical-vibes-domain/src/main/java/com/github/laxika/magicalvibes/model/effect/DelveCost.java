package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

/**
 * Allows the caster to exile cards from their graveyard to reduce the spell's generic mana cost.
 */
public record DelveCost() implements CostEffect {
    @Override
    public PaidWith paidWith() {
        return PaidWith.graveyardCards("Exile cards from your graveyard for delve", PaidWith.OPEN);
    }
}
