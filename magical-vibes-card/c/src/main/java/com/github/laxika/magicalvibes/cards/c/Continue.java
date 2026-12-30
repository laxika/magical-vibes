package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "TMC", collectorNumber = "7")
public class Continue extends Card {

    public Continue() {
        addSpellEffect(new PutCardsOntoBattlefieldEffect(
                Subjects.targetGraveyardCards(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        CardPutIntoGraveyardPredicate.thisTurn(CardPutIntoGraveyardPredicate.Way.FROM_BATTLEFIELD))),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 4)));
    }
}
