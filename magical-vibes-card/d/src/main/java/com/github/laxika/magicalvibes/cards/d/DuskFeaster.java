package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;

@CardRegistration(set = "EMN", collectorNumber = "88")
@CardRegistration(set = "SIR", collectorNumber = "109")
public class DuskFeaster extends Card {

    public DuskFeaster() {
        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(), new ReduceOwnCastCostEffect(new Fixed(2))));
    }
}
