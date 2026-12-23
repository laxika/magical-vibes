package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MayPayLifeOrEntersTappedEffect;

@CardRegistration(set = "RTR", collectorNumber = "238")
@CardRegistration(set = "RNA", collectorNumber = "245")
@CardRegistration(set = "DIS", collectorNumber = "171")
@CardRegistration(set = "ECL", collectorNumber = "262")
@CardRegistration(set = "ECL", collectorNumber = "349")
@CardRegistration(set = "EXP", collectorNumber = "8")
@CardRegistration(set = "SLD", collectorNumber = "125")
@CardRegistration(set = "RVR", collectorNumber = "273")
@CardRegistration(set = "RVR", collectorNumber = "292")
public class BloodCrypt extends Card {

    public BloodCrypt() {
        addStaticEffect(new MayPayLifeOrEntersTappedEffect(2));
    }
}
