package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

public class BindSpirit extends Card {

    public BindSpirit() {
        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);

        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(creature));
    }
}
