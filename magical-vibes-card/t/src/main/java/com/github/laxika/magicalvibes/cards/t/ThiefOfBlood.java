package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.RemoveAllCountersAsEntersForCountersEffect;

@CardRegistration(set = "C15", collectorNumber = "22")
@CardRegistration(set = "CMA", collectorNumber = "71")
public class ThiefOfBlood extends Card {

    public ThiefOfBlood() {
        addStaticEffect(RemoveAllCountersAsEntersForCountersEffect.fromAllPermanents(CounterType.PLUS_ONE_PLUS_ONE));
    }
}
