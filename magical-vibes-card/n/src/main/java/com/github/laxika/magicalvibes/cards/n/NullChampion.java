package com.github.laxika.magicalvibes.cards.n;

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
import com.github.laxika.magicalvibes.model.effect.RegenerateEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "121")
public class NullChampion extends Card {

    public NullChampion() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}",
                List.of(PutCountersEffect.onSelf(CounterType.LEVEL)),
                "Level up {3} ({3}: Put a level counter on this. Level up only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(1, CounterType.LEVEL),
                        new NotCondition(Conditions.countersOnSourceAtLeast(4, CounterType.LEVEL)))),
                new SetBasePowerToughnessEffect(4, 2, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(4, CounterType.LEVEL),
                new SetBasePowerToughnessEffect(7, 3, Subjects.source())));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{B}",
                List.of(new RegenerateEffect()),
                "{B}: Regenerate this creature."
        ).withActivationCondition(Conditions.countersOnSourceAtLeast(4, CounterType.LEVEL),
                "Null Champion needs level 4 or more"));
    }
}
