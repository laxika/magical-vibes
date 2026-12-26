package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "INR", collectorNumber = "50")
@CardRegistration(set = "VOW", collectorNumber = "44")
@CardRegistration(set = "DBL", collectorNumber = "311")
public class VoiceOfTheBlessed extends Card {

    public VoiceOfTheBlessed() {
        // Whenever you gain life, put a +1/+1 counter on this creature.
        addTrigger(Triggers.youGainLife(), PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE));

        // As long as this creature has four or more +1/+1 counters on it, it has flying and vigilance.
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(4, CounterType.PLUS_ONE_PLUS_ONE),
                new GrantKeywordEffect(Keyword.FLYING, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(4, CounterType.PLUS_ONE_PLUS_ONE),
                new GrantKeywordEffect(Keyword.VIGILANCE, Subjects.source())));

        // As long as this creature has ten or more +1/+1 counters on it, it has indestructible.
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(10, CounterType.PLUS_ONE_PLUS_ONE),
                new GrantKeywordEffect(Keyword.INDESTRUCTIBLE, Subjects.source())));
    }
}
