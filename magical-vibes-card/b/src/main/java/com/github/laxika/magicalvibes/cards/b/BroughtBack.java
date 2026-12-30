package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;

import java.util.List;

@CardRegistration(set = "M20", collectorNumber = "9")
@CardRegistration(set = "TLE", collectorNumber = "1")
public class BroughtBack extends Card {

    public BroughtBack() {
        addSpellEffect(new PutCardsOntoBattlefieldEffect(
                Subjects.targetGraveyardCards(new CardAllOfPredicate(List.of(
                        new CardIsPermanentPredicate(),
                        CardPutIntoGraveyardPredicate.thisTurn(CardPutIntoGraveyardPredicate.Way.FROM_BATTLEFIELD))),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2)).enteringTapped());
    }
}
