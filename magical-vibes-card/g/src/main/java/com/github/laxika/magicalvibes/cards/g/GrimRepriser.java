package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.NoncombatDamageDealtToOpponentsThisTurn;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "136")
public class GrimRepriser extends Card {

    public GrimRepriser() {
        // {B}{R}: Return this card from your graveyard to the battlefield with a finality counter on it.
        // Activate only if an opponent has been dealt noncombat damage this turn.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{B}{R}",
                List.of(new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard())
                        .withCounters(CounterType.FINALITY, 1)),
                "{B}{R}: Return this card from your graveyard to the battlefield with a finality counter on it. Activate only if an opponent has been dealt noncombat damage this turn."
        ).withActivationCondition(
                AmountComparison.atLeast(new NoncombatDamageDealtToOpponentsThisTurn(), 1),
                "Activate only if an opponent has been dealt noncombat damage this turn"
        ));
    }
}
