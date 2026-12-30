package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate.Way;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;

import java.util.List;

@CardRegistration(set = "M13", collectorNumber = "14")
public class FaithsReward extends Card {

    public FaithsReward() {
        // Return to the battlefield all permanent cards in your graveyard that were put there
        // from the battlefield this turn.
        addSpellEffect(PutCardsOntoBattlefieldEffect.allFromYourGraveyard(new CardAllOfPredicate(List.of(
                new CardIsPermanentPredicate(),
                CardPutIntoGraveyardPredicate.thisTurn(Way.FROM_BATTLEFIELD)))));
    }
}
