package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "5DN", collectorNumber = "14")
public class RoarOfReclamation extends Card {

    public RoarOfReclamation() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.allFromGraveyardsOf(Subjects.eachPlayer(),
                new CardTypePredicate(CardType.ARTIFACT)));
    }
}
