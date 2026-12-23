package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "DMU", collectorNumber = "245")
@CardRegistration(set = "TDC", collectorNumber = "353")
@CardRegistration(set = "FIC", collectorNumber = "383")
public class ContaminatedAquifer extends Card {

    public ContaminatedAquifer() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());
    }
}
