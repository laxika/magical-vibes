package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardStatAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "246")
@CardRegistration(set = "SOC", collectorNumber = "336")
public class VenerableWarsinger extends Card {

    public VenerableWarsinger() {
        // Whenever this creature deals combat damage to a player, you may return target creature card
        // with mana value X or less from your graveyard to the battlefield, where X is the damage dealt.
        addTrigger(Triggers.dealsCombatDamageToPlayer(), new MayEffect(
                PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        CardStatAmountPredicate.manaValueAtMost(new EventValue())))),
                "Return target creature card to the battlefield?"));
    }
}
