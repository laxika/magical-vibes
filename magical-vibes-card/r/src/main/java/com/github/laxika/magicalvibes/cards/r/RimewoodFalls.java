package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "KHM", collectorNumber = "266")
public class RimewoodFalls extends Card {

    public RimewoodFalls() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());
    }
}
