package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "IKO", collectorNumber = "250")
public class KetriaTriome extends Card {

    public KetriaTriome() {
        addStaticEffect(new EntersTappedEffect());
        addCycling("{3}");
    }
}
