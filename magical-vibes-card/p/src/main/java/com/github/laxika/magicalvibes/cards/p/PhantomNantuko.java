package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;

import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "JUD", collectorNumber = "128")
@CardRegistration(set = "C13", collectorNumber = "160")
@CardRegistration(set = "CMA", collectorNumber = "133")
public class PhantomNantuko extends Card {

    public PhantomNantuko() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(2)));
        addStaticEffect(PreventDamageEffect.to(Subjects.source()).andThen(PreventionRider.of(
                RemoveCountersEffect.fromSelf(CounterType.PLUS_ONE_PLUS_ONE, 1)).countingUnpreventable()));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)),
                "{T}: Put a +1/+1 counter on this creature."
        ));
    }
}
