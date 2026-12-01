package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BlockerCountRestrictionEffect;

@CardRegistration(set = "LCI", collectorNumber = "162")
@CardRegistration(set = "LCI", collectorNumber = "322")
public class RampagingCeratops extends Card {

    public RampagingCeratops() {
        addStaticEffect(BlockerCountRestrictionEffect.atLeast(3));
    }
}
