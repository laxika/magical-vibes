package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "DMU", collectorNumber = "254")
@CardRegistration(set = "SOC", collectorNumber = "402")
@CardRegistration(set = "MKC", collectorNumber = "285")
@CardRegistration(set = "FIC", collectorNumber = "418")
public class SacredPeaks extends Card {

    public SacredPeaks() {
        addStaticEffect(new EntersTappedEffect());
    }
}
