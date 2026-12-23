package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "KHM", collectorNumber = "248")
public class AlpineMeadow extends Card {

    public AlpineMeadow() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());
    }
}
