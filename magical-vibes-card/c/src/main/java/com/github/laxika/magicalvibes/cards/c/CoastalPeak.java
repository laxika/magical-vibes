package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "SOC", collectorNumber = "52")
@CardRegistration(set = "SOC", collectorNumber = "100")
@CardRegistration(set = "MSC", collectorNumber = "232")
@CardRegistration(set = "MSC", collectorNumber = "467")
public class CoastalPeak extends Card {

    public CoastalPeak() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());

        // Cycling {2} ({2}, Discard this card: Draw a card.) — discard cost is intrinsic.
        addCycling("{2}");
    }
}
