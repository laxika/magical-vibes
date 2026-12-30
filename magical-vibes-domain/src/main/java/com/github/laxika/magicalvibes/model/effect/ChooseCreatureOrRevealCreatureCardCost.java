package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.Takes;

/**
 * Additional cast cost to choose a creature the caster controls or reveal a creature card from
 * the caster's hand.
 */
public record ChooseCreatureOrRevealCreatureCardCost() implements CostEffect {
    @Override
    public PaidWith paidWith() {
        return PaidWith.permanentsOrHandCards(CostAction.BEHOLD, "Choose a creature you control or reveal a creature card",
                1, Takes.ONE);
    }
}
