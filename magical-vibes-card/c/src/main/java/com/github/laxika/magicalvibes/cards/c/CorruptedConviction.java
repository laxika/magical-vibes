package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

@CardRegistration(set = "OTJ", collectorNumber = "84")
@CardRegistration(set = "MOM", collectorNumber = "98")
public class CorruptedConviction extends Card {

    public CorruptedConviction() {
        // As an additional cost to cast this spell, sacrifice a creature.
        addCastingCost(SacrificePermanentCost.creature());
        // Draw two cards.
        addSpellEffect(new DrawCardEffect(2));
    }
}
