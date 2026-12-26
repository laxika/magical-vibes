package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.PlayerRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "KHC", collectorNumber = "4")
public class HeroOfBretagard extends Card {

    public HeroOfBretagard() {
        PutCountersEffect counters = PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, new EventValue());
        addTrigger(new TriggerCondition(Triggers.exiledFrom(Set.of(Zone.HAND),
                null, ObjectRelation.YOU_OWN)), TriggerOptions.ONE_OR_MORE, counters);
        addTrigger(new TriggerCondition(Triggers.exiledFrom(Set.of(Zone.BATTLEFIELD),
                null, ObjectRelation.ANOTHER).causedBy(PlayerRelation.YOU)), TriggerOptions.ONE_OR_MORE, counters);

        addTypeWithKeyword(5, CardSubtype.ANGEL, Keyword.FLYING);
        addTypeWithKeyword(10, CardSubtype.GOD, Keyword.INDESTRUCTIBLE);
    }

    private void addTypeWithKeyword(int counters, CardSubtype subtype, Keyword keyword) {
        Condition enoughCounters =
                Conditions.countersOnSourceAtLeast(counters, CounterType.PLUS_ONE_PLUS_ONE);
        ConditionalEffect hasType = new ConditionalEffect(
                enoughCounters, new GrantSubtypeEffect(subtype, Subjects.source()));
        addStaticEffect(hasType);
        addStaticEffect(new ConditionalEffect(enoughCounters,
                new GrantKeywordEffect(keyword, Subjects.source()).partOfSameAbilityAs(hasType)));
    }
}
