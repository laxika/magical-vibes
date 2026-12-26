package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "152")
public class KarganDragonlord extends Card {

    public KarganDragonlord() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{R}",
                List.of(PutCountersEffect.onSelf(CounterType.LEVEL)),
                "Level up {R} ({R}: Put a level counter on this. Level up only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED
        ));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{R}",
                List.of(BoostEffect.self(1, 0)),
                "{R}: This creature gets +1/+0 until end of turn."
        ).withActivationCondition(Conditions.countersOnSourceAtLeast(8, CounterType.LEVEL),
                "This creature has level 8 or more"));

        addStaticEffect(new RemoveKeywordEffect(Keyword.FLYING, Subjects.source()));
        addStaticEffect(new RemoveKeywordEffect(Keyword.TRAMPLE, Subjects.source()));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(4, CounterType.LEVEL),
                new GrantKeywordEffect(Keyword.FLYING, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(4, CounterType.LEVEL),
                        new NotCondition(Conditions.countersOnSourceAtLeast(8, CounterType.LEVEL)))),
                new SetBasePowerToughnessEffect(4, 4, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(8, CounterType.LEVEL),
                new SetBasePowerToughnessEffect(8, 8, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(8, CounterType.LEVEL),
                new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.source())));
    }
}
