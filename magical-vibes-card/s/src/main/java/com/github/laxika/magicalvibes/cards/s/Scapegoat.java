package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "STH", collectorNumber = "14")
public class Scapegoat extends Card {

    public Scapegoat() {
        addCastingCost(SacrificePermanentCost.creature());
        target(TargetFilters.creatureYouControl(), 0, Integer.MAX_VALUE)
                .addSpellEffect(ReturnToHandEffect.target());
    }
}
