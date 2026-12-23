package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "KHM", collectorNumber = "262")
public class IceTunnel extends Card {

    public IceTunnel() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());
    }
}
