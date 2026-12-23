package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "IKO", collectorNumber = "259")
public class ZagothTriome extends Card {

    public ZagothTriome() {
        addStaticEffect(new EntersTappedEffect());
        addCycling("{3}");
    }
}
