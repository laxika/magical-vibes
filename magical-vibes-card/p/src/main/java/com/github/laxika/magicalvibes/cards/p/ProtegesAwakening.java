package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;

@CardRegistration(set = "FRA", collectorNumber = "37")
public class ProtegesAwakening extends Card {

    public ProtegesAwakening() {
        // Empower Jace 6.
        // Draw a card.
        addSpellEffect(new EmpowerJaceEffect(6));
        addSpellEffect(new DrawCardEffect(1));
    }
}
