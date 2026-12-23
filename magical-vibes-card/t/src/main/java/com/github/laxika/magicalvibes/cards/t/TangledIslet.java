package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "SOC", collectorNumber = "411")
@CardRegistration(set = "DMU", collectorNumber = "258")
@CardRegistration(set = "DSC", collectorNumber = "306")
@CardRegistration(set = "FIC", collectorNumber = "434")
public class TangledIslet extends Card {

    public TangledIslet() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());
    }
}
