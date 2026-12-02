package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

@CardRegistration(set = "SCG", collectorNumber = "73")
public class Skulltap extends Card {

    public Skulltap() {
        addCastingCost(SacrificePermanentCost.creature());
        addSpellEffect(new DrawCardEffect(2));
    }
}
