package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "156")
public class LordOfShatterskullPass extends Card {

    public LordOfShatterskullPass() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{R}",
                List.of(PutCountersEffect.onSelf(CounterType.LEVEL)),
                "Level up {1}{R} ({1}{R}: Put a level counter on this. Level up only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(1, CounterType.LEVEL),
                new SetBasePowerToughnessEffect(6, 6, Subjects.source())));
        // Level 6+ is a static ability that grants the attack trigger, not an intervening "if", so the
        // level requirement is only checked when the attack happens (CR 711.2, CR 603.4).
        addTrigger(Triggers.attacks(), TriggerOptions.DEFAULT.withEventCondition(
                Conditions.countersOnSourceAtLeast(6, CounterType.LEVEL)),
                DealDamageEffect.toEach(
                        Subjects.controlledBy(Subjects.defendingPlayer(), new PermanentIsCreaturePredicate()),
                        6));
    }
}
