package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.OpponentsControllingReturnedPermanents;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;

import java.util.List;

@CardRegistration(set = "VOC", collectorNumber = "10")
@CardRegistration(set = "VOC", collectorNumber = "48")
public class SuddenSalvation extends Card {

    public SuddenSalvation() {
        CardSubject cards = Subjects.targetGraveyardCards(new CardAllOfPredicate(List.of(
                new CardIsPermanentPredicate(),
                CardPutIntoGraveyardPredicate.thisTurn(CardPutIntoGraveyardPredicate.Way.FROM_BATTLEFIELD))),
                GraveyardSearchScope.ALL_GRAVEYARDS, 3);
        addSpellEffect(new PutCardsOntoBattlefieldEffect(cards)
                .enteringTapped().putByYouUnderControlOf(Subjects.ownersOf(cards)));
        addSpellEffect(new DrawCardEffect(new OpponentsControllingReturnedPermanents()));
    }
}
