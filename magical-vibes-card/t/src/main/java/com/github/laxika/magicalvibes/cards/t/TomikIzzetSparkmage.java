package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect;

@CardRegistration(set = "FRA", collectorNumber = "253")
public class TomikIzzetSparkmage extends Card {

    public TomikIzzetSparkmage() {
        // Prowess is a keyword loaded from Scryfall.
        // If a source you control would deal noncombat damage to an opponent or a permanent an opponent
        // controls, it deals that much damage plus 1 instead.
        addStaticEffect(new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(1, true));
    }
}
