package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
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

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "47")
public class StudentOfWarfare extends Card {

    public StudentOfWarfare() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{W}",
                List.of(PutCountersEffect.onSelf(CounterType.LEVEL)),
                "Level up {W} ({W}: Put a level counter on this. Level up only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addStaticEffect(new RemoveKeywordEffect(Keyword.FIRST_STRIKE, Subjects.source()));
        addStaticEffect(new RemoveKeywordEffect(Keyword.DOUBLE_STRIKE, Subjects.source()));
        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(2, CounterType.LEVEL),
                        new NotCondition(Conditions.countersOnSourceAtLeast(7, CounterType.LEVEL)))),
                new SetBasePowerToughnessEffect(3, 3, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(7, CounterType.LEVEL),
                new SetBasePowerToughnessEffect(4, 4, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(2, CounterType.LEVEL),
                        new NotCondition(Conditions.countersOnSourceAtLeast(7, CounterType.LEVEL)))),
                new GrantKeywordEffect(Keyword.FIRST_STRIKE, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(7, CounterType.LEVEL),
                new GrantKeywordEffect(Keyword.DOUBLE_STRIKE, Subjects.source())));
    }
}
