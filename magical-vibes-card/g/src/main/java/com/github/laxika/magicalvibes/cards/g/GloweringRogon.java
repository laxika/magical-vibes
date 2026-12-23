package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AmplifyEffect;

@CardRegistration(set = "LGN", collectorNumber = "128")
public class GloweringRogon extends Card {

    public GloweringRogon() {
        addStaticEffect(AmplifyEffect.amplify(1));
    }
}
