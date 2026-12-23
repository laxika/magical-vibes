package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "SNC", collectorNumber = "261")
public class ZiatorasProvingGround extends Card {

    public ZiatorasProvingGround() {
        addStaticEffect(new EntersTappedEffect());
        addCycling("{3}");
    }
}
