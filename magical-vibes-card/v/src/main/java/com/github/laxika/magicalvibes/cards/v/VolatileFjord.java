package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "KHM", collectorNumber = "273")
public class VolatileFjord extends Card {

    public VolatileFjord() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());
    }
}
