package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DMU", collectorNumber = "140")
public class PhoenixChick extends Card {

    public PhoenixChick() {
        addStaticEffect(new CantBlockEffect());

        addTrigger(new TriggerCondition(Triggers.youAttack(), AbilityZones.GRAVEYARD),
                TriggerOptions.DEFAULT.withEventCondition(Conditions.attackersAtLeast(3)),
                UnlessPaysEffect.youMayPay("{R}{R}", new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard())
                        .enteringTappedAndAttacking()
                        .withCounters(CounterType.PLUS_ONE_PLUS_ONE, 1)).withPrompt("Pay {R}{R} to return Phoenix Chick from your graveyard to the battlefield tapped and attacking with a +1/+1 counter on it?"));
    }
}
