package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "DMU", collectorNumber = "247")
@CardRegistration(set = "DSC", collectorNumber = "278")
@CardRegistration(set = "FIC", collectorNumber = "399")
public class GeothermalBog extends Card {

    public GeothermalBog() {
        addStaticEffect(new EntersTappedEffect());
    }
}
