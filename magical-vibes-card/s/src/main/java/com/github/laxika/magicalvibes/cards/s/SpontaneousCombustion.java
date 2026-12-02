package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

/**
 * Spontaneous Combustion — {1}{B}{R} Instant.
 * As an additional cost to cast this spell, sacrifice a creature.
 * Spontaneous Combustion deals 3 damage to each creature.
 */
@CardRegistration(set = "TMP", collectorNumber = "273")
public class SpontaneousCombustion extends Card {

    public SpontaneousCombustion() {
        // As an additional cost to cast this spell, sacrifice a creature.
        addCastingCost(SacrificePermanentCost.creature());
        // Spontaneous Combustion deals 3 damage to each creature.
        addSpellEffect(DealDamageEffect.toEachCreature(3));
    }
}
