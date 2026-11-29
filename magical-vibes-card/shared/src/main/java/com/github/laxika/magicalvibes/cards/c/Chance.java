package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;

/**
 * Chance — back half of Leave // Chance.
 * Sorcery — Aftermath (cast only from your graveyard, then exile): Discard any number of cards,
 * then draw that many cards.
 * Modeled as {@link FlashbackCast} on the back face; the engine routes graveyard casts through
 * {@code Card.graveyardCastHalf()}.
 */
public class Chance extends Card {

    public Chance() {
        // Discard any number of cards, then draw that many cards.
        addSpellEffect(SequenceEffect.of(new DiscardAnyNumberEffect(), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD))));
        // Aftermath cost equals this half's mana cost; exile after leaving the stack.
        addCastingOption(new FlashbackCast("{3}{R}"));
    }
}
