package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate.Way;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "M14", collectorNumber = "100")
public class GrimReturn extends Card {

    public GrimReturn() {
        // Choose target creature card in a graveyard that was put there from the battlefield this
        // turn. Put that card onto the battlefield under your control.
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromAGraveyard(new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                CardPutIntoGraveyardPredicate.thisTurn(Way.FROM_BATTLEFIELD)))));
    }
}
