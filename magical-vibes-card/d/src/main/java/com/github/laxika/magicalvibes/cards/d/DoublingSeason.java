package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.AddOnePlusOneCountersEffect;
import com.github.laxika.magicalvibes.model.effect.MultiplyTokenCreationEffect;

@CardRegistration(set = "FDN", collectorNumber = "216")
@CardRegistration(set = "FDN", collectorNumber = "438")
@CardRegistration(set = "FDN", collectorNumber = "428")
@CardRegistration(set = "RAV", collectorNumber = "158")
@CardRegistration(set = "MMA", collectorNumber = "141")
@CardRegistration(set = "2XM", collectorNumber = "164")
@CardRegistration(set = "WOT", collectorNumber = "52")
@CardRegistration(set = "WOT", collectorNumber = "81")
@CardRegistration(set = "WOT", collectorNumber = "101")
@CardRegistration(set = "PZA", collectorNumber = "11")
@CardRegistration(set = "CMM", collectorNumber = "283")
@CardRegistration(set = "CMM", collectorNumber = "557")
public class DoublingSeason extends Card {

    public DoublingSeason() {
        addStaticEffect(new MultiplyTokenCreationEffect(2));
        addStaticEffect(AddOnePlusOneCountersEffect.twice(CounterType.ANY, AddOnePlusOneCountersEffect.youControl())
                .byAnEffect());
    }
}
