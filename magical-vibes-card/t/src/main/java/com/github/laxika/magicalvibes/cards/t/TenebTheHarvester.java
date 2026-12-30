package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "PLC", collectorNumber = "163")
@CardRegistration(set = "2X2", collectorNumber = "282")
@CardRegistration(set = "CMD", collectorNumber = "230")
@CardRegistration(set = "C17", collectorNumber = "198")
public class TenebTheHarvester extends Card {

    public TenebTheHarvester() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                UnlessPaysEffect.youMayPay("{2}{B}", PutCardsOntoBattlefieldEffect.targetFromAGraveyard(
                        new CardTypePredicate(CardType.CREATURE))).withPrompt("Pay {2}{B} to return target creature card to the battlefield?"));
    }
}
