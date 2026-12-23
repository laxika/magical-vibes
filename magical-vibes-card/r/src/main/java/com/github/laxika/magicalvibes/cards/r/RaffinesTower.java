package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "SNC", collectorNumber = "254")
public class RaffinesTower extends Card {

    public RaffinesTower() {
        addStaticEffect(new EntersTappedEffect());

        addCycling("{3}");
    }
}
