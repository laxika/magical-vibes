package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "28")
@CardRegistration(set = "DDG", collectorNumber = "16")
@CardRegistration(set = "DDP", collectorNumber = "4")
public class KabiraVindicator extends Card {

    public KabiraVindicator() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{W}",
                List.of(PutCountersEffect.onSelf(CounterType.LEVEL)),
                "Level up {2}{W} ({2}{W}: Put a level counter on this. Level up only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(2, CounterType.LEVEL),
                new SetBasePowerToughnessEffect(3, 6, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(5, CounterType.LEVEL),
                new SetBasePowerToughnessEffect(4, 8, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(2, CounterType.LEVEL),
                        new NotCondition(Conditions.countersOnSourceAtLeast(5, CounterType.LEVEL)))),
                new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(5, CounterType.LEVEL),
                new StaticBoostEffect(2, 2, Subjects.otherCreaturesYouControl())));
    }
}
