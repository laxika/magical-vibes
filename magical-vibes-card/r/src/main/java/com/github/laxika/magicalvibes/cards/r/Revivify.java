package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.CreatureCardsInGraveyardFromBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RollD20Effect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate.Way;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "AFC", collectorNumber = "10")
public class Revivify extends Card {

    public Revivify() {
        CardPredicate thoseCards = new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        CardPutIntoGraveyardPredicate.thisTurn(Way.FROM_BATTLEFIELD)));
        PutCardsIntoHandEffect returnToHand = PutCardsIntoHandEffect.allFromYourGraveyard(thoseCards);
        PutCardsOntoBattlefieldEffect returnToBattlefield = PutCardsOntoBattlefieldEffect.allFromYourGraveyard(
                thoseCards);

        addSpellEffect(RollD20Effect.withAddedAmount(
                new CreatureCardsInGraveyardFromBattlefieldThisTurn(), returnToHand, returnToBattlefield));
    }
}
