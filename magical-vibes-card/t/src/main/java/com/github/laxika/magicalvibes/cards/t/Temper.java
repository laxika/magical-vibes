package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "STH", collectorNumber = "20")
public class Temper extends Card {

    public Temper() {
        addSpellEffect(PreventDamageEffect.to(Subjects.target()).preventingNext(new XValue()).andThen(PreventionRider.forEachRecipient(
                new PutCountersEffect(Subjects.triggering(), CounterType.PLUS_ONE_PLUS_ONE, new EventValue()))));
    }
}
