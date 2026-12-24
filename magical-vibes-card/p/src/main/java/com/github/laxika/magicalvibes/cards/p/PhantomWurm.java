package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "TSP", collectorNumber = "211")
@CardRegistration(set = "TSR", collectorNumber = "224")
public class PhantomWurm extends Card {

    public PhantomWurm() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(4)));
        addStaticEffect(PreventDamageEffect.to(Subjects.source()).andThen(PreventionRider.of(
                RemoveCountersEffect.fromSelf(CounterType.PLUS_ONE_PLUS_ONE, 1)).countingUnpreventable()));
    }
}
