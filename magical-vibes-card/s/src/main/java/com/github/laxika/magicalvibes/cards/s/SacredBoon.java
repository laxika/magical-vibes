package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "5ED", collectorNumber = "57")
@CardRegistration(set = "ICE", collectorNumber = "50")
@CardRegistration(set = "ME2", collectorNumber = "33")
public class SacredBoon extends Card {

    public SacredBoon() {
        addSpellEffect(PreventDamageEffect.nextToTargetCreature(3).andThen(PreventionRider.forEachRecipient(
                new PutCountersEffect(Subjects.triggering(), CounterType.PLUS_ZERO_PLUS_ONE, new EventValue())).atNextEndStep()));
    }
}
