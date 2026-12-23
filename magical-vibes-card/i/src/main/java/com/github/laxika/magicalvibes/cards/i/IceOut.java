package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;

@CardRegistration(set = "WOE", collectorNumber = "54")
public class IceOut extends Card {

    public IceOut() {
        addSpellEffect(new CounterSpellEffect());
        addStaticEffect(KickerEffect.bargain());
        addStaticEffect(new ConditionalEffect(
                new Kicked(), new ReduceOwnCastCostEffect(new Fixed(1))));
    }
}
