package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "DMU", collectorNumber = "249")
@CardRegistration(set = "FIC", collectorNumber = "404")
public class IdyllicBeachfront extends Card {

    public IdyllicBeachfront() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());
    }
}
