package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;

/**
 * "You may cast this spell as though it had flash if you pay {N} more to cast it" (Rout, Harbinger of the Tides): a
 * permission to cast the card any time its owner could cast an instant, which, when it is what lets the card be cast
 * then, increases the spell's total cost by {@code genericAmount} generic mana (CR 601.2f). It is a cost increase, not
 * an alternative cost, so it adds to whatever cost the cast pays: the mana cost, an alternative cost (CR 118.9a) or a
 * flashback cost.
 *
 * @param genericAmount the generic mana the cast costs more
 */
public record FlashSurchargeCast(int genericAmount) implements CastingOption {

    @Override
    public ManaCastingCost mana() {
        return null;
    }

    @Override
    public List<CostEffect> costs() {
        return List.of();
    }
}
