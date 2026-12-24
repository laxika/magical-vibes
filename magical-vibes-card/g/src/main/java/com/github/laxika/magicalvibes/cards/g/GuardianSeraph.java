package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "M10", collectorNumber = "13")
public class GuardianSeraph extends Card {

    public GuardianSeraph() {
        addStaticEffect(PreventDamageEffect.toYou().fromSourcesOpponentsControl().preventing(1));
    }
}
