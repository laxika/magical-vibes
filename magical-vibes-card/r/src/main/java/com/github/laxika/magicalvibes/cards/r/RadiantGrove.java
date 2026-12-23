package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "DMU", collectorNumber = "253")
@CardRegistration(set = "FIC", collectorNumber = "414")
public class RadiantGrove extends Card {

    public RadiantGrove() {
        addStaticEffect(new EntersTappedEffect());
    }
}
