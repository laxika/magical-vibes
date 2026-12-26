package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "137")
public class BrimstoneMage extends Card {

    public BrimstoneMage() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}{R}",
                List.of(PutCountersEffect.onSelf(CounterType.LEVEL)),
                "Level up {3}{R} ({3}{R}: Put a level counter on this. Level up only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(1, CounterType.LEVEL),
                        new NotCondition(Conditions.countersOnSourceAtLeast(3, CounterType.LEVEL)))),
                new SetBasePowerToughnessEffect(2, 3, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(3, CounterType.LEVEL),
                new SetBasePowerToughnessEffect(2, 4, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(1, CounterType.LEVEL),
                        new NotCondition(Conditions.countersOnSourceAtLeast(3, CounterType.LEVEL)))),
                new GrantActivatedAbilityEffect(damageAbility(1), Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(3, CounterType.LEVEL),
                new GrantActivatedAbilityEffect(damageAbility(3), Subjects.source())));
    }

    private static ActivatedAbility damageAbility(int amount) {
        return new ActivatedAbility(
                true,
                null,
                List.of(DealDamageEffect.toAnyTarget(amount)),
                "{T}: Brimstone Mage deals " + amount + " damage to any target."
        );
    }
}
