package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "THB", collectorNumber = "296")
public class IronscaleHydra extends Card {

    public IronscaleHydra() {
        addStaticEffect(PreventDamageEffect.to(Subjects.source()).from(new PermanentIsCreaturePredicate())
                .combatOnly().andThen(PreventionRider.forEachSource(
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)).countingUnpreventable()));
    }
}
