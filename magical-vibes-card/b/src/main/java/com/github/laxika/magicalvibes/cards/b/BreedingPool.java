package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MayPayLifeOrEntersTappedEffect;

@CardRegistration(set = "GTC", collectorNumber = "240")
@CardRegistration(set = "RNA", collectorNumber = "246")
@CardRegistration(set = "EOE", collectorNumber = "251")
@CardRegistration(set = "DIS", collectorNumber = "172")
@CardRegistration(set = "EXP", collectorNumber = "15")
@CardRegistration(set = "SLD", collectorNumber = "132")
@CardRegistration(set = "RVR", collectorNumber = "275")
@CardRegistration(set = "RVR", collectorNumber = "293")
public class BreedingPool extends Card {

    public BreedingPool() {
        addStaticEffect(new MayPayLifeOrEntersTappedEffect(2));
    }
}
