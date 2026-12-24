package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "AKH", collectorNumber = "23")
@CardRegistration(set = "AKR", collectorNumber = "31")
public class ProtectionOfTheHekma extends Card {

    public ProtectionOfTheHekma() {
        addStaticEffect(PreventDamageEffect.toYou().fromSourcesOpponentsControl().preventing(1));
    }
}
