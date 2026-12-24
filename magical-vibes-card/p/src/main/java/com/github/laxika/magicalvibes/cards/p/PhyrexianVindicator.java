package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ONE", collectorNumber = "27")
public class PhyrexianVindicator extends Card {

    public PhyrexianVindicator() {
        addStaticEffect(PreventDamageEffect.to(Subjects.source()).andThen(
                new QueueReflexiveAbilityEffect(DealDamageEffect.toAnyOtherTarget(new EventValue()))));
    }
}
