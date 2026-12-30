package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

/** Spellmorph Raise Dead — return a creature card from your graveyard to your hand. */
@CardRegistration(set = "MB1", collectorNumber = "46")
public class SpellmorphRaiseDead extends Card {

    public SpellmorphRaiseDead() {
        addSpellmorph("{B}");
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE)));
    }
}
