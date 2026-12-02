package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "M14", collectorNumber = "127")
public class BarrageOfExpendables extends Card {

    public BarrageOfExpendables() {
        // {R}, Sacrifice a creature: This enchantment deals 1 damage to any target.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{R}",
                List.of(
                        SacrificePermanentCost.creature(),
                        DealDamageEffect.toAnyTarget(1)
                ),
                "{R}, Sacrifice a creature: This enchantment deals 1 damage to any target."
        ));
    }
}
