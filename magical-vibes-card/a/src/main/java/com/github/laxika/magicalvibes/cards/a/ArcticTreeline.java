package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "KHM", collectorNumber = "249")
public class ArcticTreeline extends Card {

    public ArcticTreeline() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());
    }
}
