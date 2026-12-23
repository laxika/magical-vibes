package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.amount.ColorsSpentToCast;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;

@CardRegistration(set = "5DN", collectorNumber = "152")
@CardRegistration(set = "MM2", collectorNumber = "229")
@CardRegistration(set = "MMA", collectorNumber = "215")
public class SkyreachManta extends Card {

    public SkyreachManta() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new ColorsSpentToCast()));
    }
}
