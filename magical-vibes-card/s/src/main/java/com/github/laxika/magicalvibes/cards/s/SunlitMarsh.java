package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "DMU", collectorNumber = "257")
@CardRegistration(set = "SOC", collectorNumber = "409")
@CardRegistration(set = "FIC", collectorNumber = "431")
public class SunlitMarsh extends Card {

    public SunlitMarsh() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());
    }
}
