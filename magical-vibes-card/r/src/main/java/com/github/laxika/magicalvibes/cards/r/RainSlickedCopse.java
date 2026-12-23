package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "ECC", collectorNumber = "23")
@CardRegistration(set = "ECC", collectorNumber = "43")
@CardRegistration(set = "TMC", collectorNumber = "71")
@CardRegistration(set = "SOC", collectorNumber = "397")
public class RainSlickedCopse extends Card {

    public RainSlickedCopse() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());

        addCycling("{2}");
    }
}
