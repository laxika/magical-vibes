package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "RAV", collectorNumber = "86")
public class EmptyTheCatacombs extends Card {

    public EmptyTheCatacombs() {
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsInGraveyards(
                Subjects.eachPlayer(),
                new CardTypePredicate(CardType.CREATURE))));
    }
}
