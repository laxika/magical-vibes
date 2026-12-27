package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "NEO", collectorNumber = "49")
public class CovertTechnician extends Card {

    public CovertTechnician() {
        addNinjutsu("{1}{U}");

        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new MayEffect(
                        PutCardsOntoBattlefieldEffect.fromYourHand(new CardAllOfPredicate(List.of(
                                        new CardTypePredicate(CardType.ARTIFACT),
                                        new CardManaValueAtMostAmountPredicate(new EventValue()))),
                                "an artifact card with mana value less than or equal to that damage"),
                        "Put an artifact card from your hand onto the battlefield?"));
    }
}
