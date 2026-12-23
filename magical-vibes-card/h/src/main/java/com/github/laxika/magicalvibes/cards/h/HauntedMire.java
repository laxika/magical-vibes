package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "DMU", collectorNumber = "248")
@CardRegistration(set = "SOC", collectorNumber = "379")
@CardRegistration(set = "TDC", collectorNumber = "369")
@CardRegistration(set = "BLC", collectorNumber = "311")
public class HauntedMire extends Card {

    public HauntedMire() {
        addStaticEffect(new EntersTappedEffect());
    }
}
