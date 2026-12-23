package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "IKO", collectorNumber = "251")
public class RaugrinTriome extends Card {

    public RaugrinTriome() {
        addStaticEffect(new EntersTappedEffect());
        addCycling("{3}");
    }
}
