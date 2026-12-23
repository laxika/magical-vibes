package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "KHM", collectorNumber = "274")
public class WoodlandChasm extends Card {

    public WoodlandChasm() {
        addStaticEffect(new EntersTappedEffect());
    }
}
