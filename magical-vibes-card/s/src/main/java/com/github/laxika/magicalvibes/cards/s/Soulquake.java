package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "ARB", collectorNumber = "30")
public class Soulquake extends Card {

    public Soulquake() {
        // Return all creatures on the battlefield to their owners' hands.
        addSpellEffect(ReturnToHandEffect.allPermanentsMatching(new PermanentIsCreaturePredicate()));
        // Return all creature cards in graveyards to their owners' hands.
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsInGraveyards(
                Subjects.eachPlayer(),
                new CardTypePredicate(CardType.CREATURE))));
    }
}
