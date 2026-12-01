package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BlockerCountRestrictionEffect;

public class SinuousPredator extends Card {

    public SinuousPredator() {
        addStaticEffect(BlockerCountRestrictionEffect.atMost(1));
    }
}
