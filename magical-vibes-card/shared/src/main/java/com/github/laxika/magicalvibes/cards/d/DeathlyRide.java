package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

public class DeathlyRide extends Card {

    public DeathlyRide() {
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE)));
    }
}
