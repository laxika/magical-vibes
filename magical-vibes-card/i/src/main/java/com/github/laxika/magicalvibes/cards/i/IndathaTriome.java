package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "IKO", collectorNumber = "248")
public class IndathaTriome extends Card {

    public IndathaTriome() {
        addStaticEffect(new EntersTappedEffect());
        addCycling("{3}");
    }
}
