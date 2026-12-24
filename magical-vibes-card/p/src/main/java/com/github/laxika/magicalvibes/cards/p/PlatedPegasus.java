package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "TSP", collectorNumber = "34")
public class PlatedPegasus extends Card {

    public PlatedPegasus() {
        addStaticEffect(PreventDamageEffect.toEveryone().fromSpells().preventing(1));
    }
}
