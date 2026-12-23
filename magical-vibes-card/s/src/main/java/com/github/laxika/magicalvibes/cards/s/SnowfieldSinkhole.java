package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "KHM", collectorNumber = "269")
public class SnowfieldSinkhole extends Card {

    public SnowfieldSinkhole() {
        addStaticEffect(new EntersTappedEffect());
    }
}
