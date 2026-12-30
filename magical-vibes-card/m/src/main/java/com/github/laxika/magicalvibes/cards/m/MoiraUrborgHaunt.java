package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate.Way;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DMC", collectorNumber = "6")
@CardRegistration(set = "DMC", collectorNumber = "82")
public class MoiraUrborgHaunt extends Card {

    public MoiraUrborgHaunt() {
        // Whenever Moira deals combat damage to a player, return to the battlefield target creature
        // card in your graveyard that was put there from the battlefield this turn.
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        CardPutIntoGraveyardPredicate.thisTurn(Way.FROM_BATTLEFIELD)))));
    }
}
