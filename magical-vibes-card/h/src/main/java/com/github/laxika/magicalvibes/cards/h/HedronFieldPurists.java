package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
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

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "25")
public class HedronFieldPurists extends Card {

    public HedronFieldPurists() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{W}",
                List.of(PutCountersEffect.onSelf(CounterType.LEVEL)),
                "Level up {2}{W} ({2}{W}: Put a level counter on this. Level up only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(1, CounterType.LEVEL),
                        new NotCondition(Conditions.countersOnSourceAtLeast(5, CounterType.LEVEL)))),
                new SetBasePowerToughnessEffect(1, 4, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(5, CounterType.LEVEL),
                new SetBasePowerToughnessEffect(2, 5, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(1, CounterType.LEVEL),
                        new NotCondition(Conditions.countersOnSourceAtLeast(5, CounterType.LEVEL)))),
                prevention(1)));
        addStaticEffect(preventionAtLevel(5, 2));
    }

    private ConditionalEffect preventionAtLevel(int level, int amount) {
        return new ConditionalEffect(Conditions.countersOnSourceAtLeast(level, CounterType.LEVEL), prevention(amount));
    }

    private static PreventDamageEffect prevention(int amount) {
        return PreventDamageEffect.toYouAnd(Subjects.creaturesYouControl()).preventing(amount);
    }
}
