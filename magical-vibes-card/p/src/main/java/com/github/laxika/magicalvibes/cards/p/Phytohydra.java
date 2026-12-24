package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.DamagePutsCountersInsteadEffect;

@CardRegistration(set = "RAV", collectorNumber = "218")
@CardRegistration(set = "RVR", collectorNumber = "210")
public class Phytohydra extends Card {

    public Phytohydra() {
        addStaticEffect(new DamagePutsCountersInsteadEffect(CounterType.PLUS_ONE_PLUS_ONE));
    }
}
