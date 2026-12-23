package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "SOC", collectorNumber = "60")
@CardRegistration(set = "SOC", collectorNumber = "108")
public class UmbralExpanse extends Card {

    public UmbralExpanse() {
        addStaticEffect(new EntersTappedEffect());
        addCycling("{2}");
    }
}
