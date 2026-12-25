package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.SpellsWithChosenNameCantBeCastEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.ChooseCardNameAtResolutionEffect;

/**
 * Comply — back half of Failure // Comply.
 * Sorcery — Aftermath (cast only from your graveyard, then exile): Choose a card name. Until your
 * next turn, your opponents can't cast spells with the chosen name.
 * Modeled as {@link FlashbackCast} on the back face; the engine routes graveyard casts through
 * {@code Card.graveyardCastHalf()}.
 */
public class Comply extends Card {

    public Comply() {
        // Choose a card name. Until your next turn, your opponents can't cast spells with the chosen name.
        addSpellEffect(new ChooseCardNameAtResolutionEffect());
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilYourNextTurn(
                new SpellsWithChosenNameCantBeCastEffect(true)));

        // Aftermath cost equals this half's mana cost; exile after leaving the stack.
        addCastingOption(new FlashbackCast("{W}"));
    }
}
