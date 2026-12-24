package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;

@CardRegistration(set = "AKH", collectorNumber = "23")
@CardRegistration(set = "AKR", collectorNumber = "31")
public class ProtectionOfTheHekma extends Card {

    public ProtectionOfTheHekma() {
        addStaticEffect(PreventDamageToRecipientsEffect.toYou().fromSourcesOpponentsControl().preventing(1));
    }
}
