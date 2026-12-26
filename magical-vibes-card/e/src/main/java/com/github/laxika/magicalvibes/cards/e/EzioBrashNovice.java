package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ACR", collectorNumber = "55")
public class EzioBrashNovice extends Card {

    public EzioBrashNovice() {
        addTrigger(Triggers.attacks(),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE));
        Condition twoCounters = Conditions.countersOnSourceAtLeast(2, CounterType.ANY);
        ConditionalEffect isAssassin = new ConditionalEffect(
                twoCounters, new GrantSubtypeEffect(CardSubtype.ASSASSIN, Subjects.source()));
        addStaticEffect(isAssassin);
        addStaticEffect(new ConditionalEffect(
                twoCounters,
                new GrantKeywordEffect(Keyword.FIRST_STRIKE, Subjects.source()).partOfSameAbilityAs(isAssassin)));
    }
}
