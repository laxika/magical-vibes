package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "KHM", collectorNumber = "261")
public class HighlandForest extends Card {

    public HighlandForest() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());
    }
}
