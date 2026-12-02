package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

/**
 * Finish — back half of Start // Finish.
 * Sorcery — Aftermath (cast only from your graveyard, then exile): As an additional cost to cast
 * this spell, sacrifice a creature. Destroy target creature.
 * Modeled as {@link FlashbackCast} on the back face; the engine routes graveyard casts through
 * {@code Card.graveyardCastHalf()}.
 */
public class Finish extends Card {

    public Finish() {
        // As an additional cost to cast this spell, sacrifice a creature.
        addCastingCost(SacrificePermanentCost.creature());
        // Destroy target creature.
        target(TargetFilters.creature())
                .addSpellEffect(new DestroyTargetPermanentEffect());

        // Aftermath cost equals this half's mana cost; exile after leaving the stack.
        addCastingOption(new FlashbackCast("{2}{B}"));
    }
}
