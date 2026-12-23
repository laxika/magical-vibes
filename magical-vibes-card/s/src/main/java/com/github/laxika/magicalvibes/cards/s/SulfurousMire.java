package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "KHM", collectorNumber = "270")
public class SulfurousMire extends Card {

    public SulfurousMire() {
        addStaticEffect(new EntersTappedEffect());
    }
}
