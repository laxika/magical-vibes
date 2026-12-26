package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "112")
public class GuulDrazAssassin extends Card {

    public GuulDrazAssassin() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{B}",
                List.of(PutCountersEffect.onSelf(CounterType.LEVEL)),
                "Level up {1}{B} ({1}{B}: Put a level counter on this. Level up only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(2, CounterType.LEVEL),
                        new NotCondition(Conditions.countersOnSourceAtLeast(4, CounterType.LEVEL)))),
                new SetBasePowerToughnessEffect(2, 2, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(4, CounterType.LEVEL),
                new SetBasePowerToughnessEffect(4, 4, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(2, CounterType.LEVEL),
                        new NotCondition(Conditions.countersOnSourceAtLeast(4, CounterType.LEVEL)))),
                new GrantActivatedAbilityEffect(assassinateAbility(2), Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(4, CounterType.LEVEL),
                new GrantActivatedAbilityEffect(assassinateAbility(4), Subjects.source())));
    }

    private static ActivatedAbility assassinateAbility(int amount) {
        return new ActivatedAbility(
                true,
                "{B}",
                List.of(BoostEffect.target(-amount, -amount)),
                "{B}, {T}: Target creature gets -" + amount + "/-" + amount + " until end of turn.",
                TargetFilters.creature()
        );
    }
}
