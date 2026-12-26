package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MAT", collectorNumber = "11")
@CardRegistration(set = "MAT", collectorNumber = "61")
@CardRegistration(set = "MAT", collectorNumber = "111")
@CardRegistration(set = "MAT", collectorNumber = "157")
@CardRegistration(set = "MAT", collectorNumber = "195")
public class AyarasOathsworn extends Card {

    public AyarasOathsworn() {
        Condition fourCounters = Conditions.countersOnSourceAtLeast(4, CounterType.PLUS_ONE_PLUS_ONE);
        Condition fiveCounters = Conditions.countersOnSourceAtLeast(5, CounterType.PLUS_ONE_PLUS_ONE);

        // Whenever this creature deals combat damage to a player, if it has fewer than four +1/+1
        // counters on it, put a +1/+1 counter on it. Then if it has exactly four +1/+1 counters on
        // it, search your library for a card, put it into your hand, then shuffle.
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                TriggerOptions.DEFAULT.withInterveningIf(new NotCondition(fourCounters)),
                SequenceEffect.of(
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE),
                        new ConditionalEffect(
                                new AllConditions(List.of(fourCounters, new NotCondition(fiveCounters))),
                                new SearchLibraryEffect())));
    }
}
