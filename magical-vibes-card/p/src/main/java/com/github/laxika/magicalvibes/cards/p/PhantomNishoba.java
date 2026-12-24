package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "JUD", collectorNumber = "140")
@CardRegistration(set = "DMR", collectorNumber = "193")
@CardRegistration(set = "C17", collectorNumber = "188")
public class PhantomNishoba extends Card {

    public PhantomNishoba() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(7)));
        addStaticEffect(PreventDamageEffect.to(Subjects.source()).andThen(PreventionRider.of(
                RemoveCountersEffect.fromSelf(CounterType.PLUS_ONE_PLUS_ONE, 1)).countingUnpreventable()));
        addTrigger(Triggers.dealsDamage(), new GainLifeEffect(new EventValue()));
    }
}
