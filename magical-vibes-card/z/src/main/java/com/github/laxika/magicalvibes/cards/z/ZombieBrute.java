package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AmplifyEffect;

@CardRegistration(set = "LGN", collectorNumber = "87")
public class ZombieBrute extends Card {

    public ZombieBrute() {
        addStaticEffect(AmplifyEffect.amplify(1));
    }
}
