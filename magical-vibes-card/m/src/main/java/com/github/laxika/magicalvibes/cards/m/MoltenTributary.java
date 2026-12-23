package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "DMU", collectorNumber = "251")
@CardRegistration(set = "SOC", collectorNumber = "387")
public class MoltenTributary extends Card {

    public MoltenTributary() {
        addStaticEffect(new EntersTappedEffect());
    }
}
