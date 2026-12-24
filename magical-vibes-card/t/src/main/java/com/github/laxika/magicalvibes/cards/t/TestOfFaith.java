package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "DST", collectorNumber = "17")
@CardRegistration(set = "DDG", collectorNumber = "28")
@CardRegistration(set = "TD2", collectorNumber = "29")
@CardRegistration(set = "MMA", collectorNumber = "33")
public class TestOfFaith extends Card {

    public TestOfFaith() {
        addSpellEffect(PreventDamageEffect.nextToTargetCreature(3).andThen(PreventionRider.forEachRecipient(
                new PutCountersEffect(Subjects.triggering(), CounterType.PLUS_ONE_PLUS_ONE, new EventValue()))));
    }
}
