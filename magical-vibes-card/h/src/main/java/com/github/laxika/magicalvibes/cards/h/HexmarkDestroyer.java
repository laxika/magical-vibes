package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BlockerCountRestrictionEffect;

@CardRegistration(set = "40K", collectorNumber = "36")
public class HexmarkDestroyer extends Card {

    public HexmarkDestroyer() {
        addStaticEffect(BlockerCountRestrictionEffect.atLeast(6));
        addUnearth("{4}{B}{B}");
    }
}
