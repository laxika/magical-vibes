package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.HalvedRoundedUp;
import com.github.laxika.magicalvibes.model.amount.TargetPlayerLifeTotal;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DSK", collectorNumber = "119")
public class UnstoppableSlasher extends Card {

    public UnstoppableSlasher() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new LoseLifeEffect(new HalvedRoundedUp(new TargetPlayerLifeTotal()), Subjects.targetPlayer()));

        addTrigger(Triggers.dies(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(
                        new NotCondition(Conditions.countersOnSourceAtLeast(1, CounterType.ANY))),
                new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard())
                        .enteringTapped()
                        .withCounters(CounterType.STUN, 2));
    }
}
