package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AmplifyEffect;

@CardRegistration(set = "LGN", collectorNumber = "4")
public class AvenWarhawk extends Card {

    public AvenWarhawk() {
        addStaticEffect(AmplifyEffect.amplify(1));
    }
}
