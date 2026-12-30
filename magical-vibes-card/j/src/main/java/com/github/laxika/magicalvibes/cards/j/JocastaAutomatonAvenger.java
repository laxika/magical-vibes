package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCommanderPredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MSC", collectorNumber = "108")
@CardRegistration(set = "MSC", collectorNumber = "439")
public class JocastaAutomatonAvenger extends Card {

    public JocastaAutomatonAvenger() {
        addTrigger(Triggers.creatureDealsCombatDamageToPlayer()
                        .withFilter(new PermanentIsCommanderPredicate(true)),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE));

        addTrigger(new TriggerCondition(Triggers.youAttack(), AbilityZones.GRAVEYARD),
                TriggerOptions.DEFAULT.withEventCondition(
                        Conditions.attackedWith(new PermanentIsCommanderPredicate(true))),
                new MayEffect(
                        new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).enteringTappedAndAttacking(),
                        "Return Jocasta, Automaton Avenger from your graveyard to the battlefield tapped and attacking?"));
    }
}
