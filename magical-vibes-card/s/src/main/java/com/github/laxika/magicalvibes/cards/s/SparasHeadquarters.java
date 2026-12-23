package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "SNC", collectorNumber = "257")
public class SparasHeadquarters extends Card {

    public SparasHeadquarters() {
        addStaticEffect(new EntersTappedEffect());

        addCycling("{3}");
    }
}
