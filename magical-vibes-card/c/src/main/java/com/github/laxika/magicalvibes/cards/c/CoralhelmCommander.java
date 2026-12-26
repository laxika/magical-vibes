package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "ROE", collectorNumber = "57")
@CardRegistration(set = "LCC", collectorNumber = "148")
public class CoralhelmCommander extends Card {

    public CoralhelmCommander() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(PutCountersEffect.onSelf(CounterType.LEVEL)),
                "Level up {1} ({1}: Put a level counter on this. Level up only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addStaticEffect(new RemoveKeywordEffect(Keyword.FLYING, Subjects.source()));
        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(2, CounterType.LEVEL),
                        new NotCondition(Conditions.countersOnSourceAtLeast(4, CounterType.LEVEL)))),
                new SetBasePowerToughnessEffect(3, 3, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(4, CounterType.LEVEL),
                new SetBasePowerToughnessEffect(4, 4, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(2, CounterType.LEVEL),
                new GrantKeywordEffect(Keyword.FLYING, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(4, CounterType.LEVEL),
                new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl(),
                        new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.MERFOLK)))));
    }
}
