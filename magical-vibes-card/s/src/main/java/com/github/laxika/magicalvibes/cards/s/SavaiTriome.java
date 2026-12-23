package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "IKO", collectorNumber = "253")
public class SavaiTriome extends Card {

    public SavaiTriome() {
        addStaticEffect(new EntersTappedEffect());
        addCycling("{3}");
    }
}
