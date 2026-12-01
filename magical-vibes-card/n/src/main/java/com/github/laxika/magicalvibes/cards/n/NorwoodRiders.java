package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BlockerCountRestrictionEffect;

@CardRegistration(set = "P02", collectorNumber = "139")
public class NorwoodRiders extends Card {

    public NorwoodRiders() {
        addStaticEffect(BlockerCountRestrictionEffect.atMost(1));
    }
}
