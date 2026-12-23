package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "DMU", collectorNumber = "260")
@CardRegistration(set = "BLC", collectorNumber = "353")
@CardRegistration(set = "FIC", collectorNumber = "441")
public class WoodedRidgeline extends Card {

    public WoodedRidgeline() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());
    }
}
