package com.github.laxika.magicalvibes.cards.x;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "SNC", collectorNumber = "260")
public class XandersLounge extends Card {

    public XandersLounge() {
        addStaticEffect(new EntersTappedEffect());
        addCycling("{3}");
    }
}
