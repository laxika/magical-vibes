package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.TriggeringPermanentPower;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TMT", collectorNumber = "66")
@CardRegistration(set = "TMT", collectorNumber = "265")
public class MadameNullPowerBroker extends Card {

    public MadameNullPowerBroker() {
        // A creature with 0 power as the ability resolves isn't asked about: paying 0 life for 0 counters changes
        // nothing, so the engine doesn't ask (owner decision).
        addTrigger(Triggers.enters(Triggers.CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL),
                new ConditionalEffect(AmountComparison.atLeast(new TriggeringPermanentPower(), 1),
                        UnlessPaysEffect.youMayPayLife(new TriggeringPermanentPower(),
                                PutCountersEffect.onTriggeringPermanent(CounterType.PLUS_ONE_PLUS_ONE,
                                        AmountThisWay.lifePaid()))));
    }
}
