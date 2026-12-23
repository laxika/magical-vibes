package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MayPayLifeOrEntersTappedEffect;

@CardRegistration(set = "RTR", collectorNumber = "247")
@CardRegistration(set = "GPT", collectorNumber = "164")
@CardRegistration(set = "GRN", collectorNumber = "257")
@CardRegistration(set = "ECL", collectorNumber = "267")
@CardRegistration(set = "ECL", collectorNumber = "348")
@CardRegistration(set = "EXP", collectorNumber = "12")
@CardRegistration(set = "SLD", collectorNumber = "129")
@CardRegistration(set = "RVR", collectorNumber = "288")
@CardRegistration(set = "RVR", collectorNumber = "298")
public class SteamVents extends Card {

    public SteamVents() {
        addStaticEffect(new MayPayLifeOrEntersTappedEffect(2));
    }
}
