package com.github.laxika.magicalvibes.cards.n;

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

@CardRegistration(set = "ROE", collectorNumber = "119")
public class NirkanaCutthroat extends Card {

    public NirkanaCutthroat() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{B}",
                List.of(PutCountersEffect.onSelf(CounterType.LEVEL)),
                "Level up {2}{B} ({2}{B}: Put a level counter on this. Level up only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addStaticEffect(new RemoveKeywordEffect(Keyword.FIRST_STRIKE, Subjects.source()));
        addStaticEffect(new ConditionalEffect(
                new NotCondition(Conditions.countersOnSourceAtLeast(1, CounterType.LEVEL)),
                new RemoveKeywordEffect(Keyword.DEATHTOUCH, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(1, CounterType.LEVEL),
                        new NotCondition(Conditions.countersOnSourceAtLeast(3, CounterType.LEVEL)))),
                new SetBasePowerToughnessEffect(4, 3, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(3, CounterType.LEVEL),
                new SetBasePowerToughnessEffect(5, 4, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(3, CounterType.LEVEL),
                new GrantKeywordEffect(Keyword.FIRST_STRIKE, Subjects.source())));
    }
}
