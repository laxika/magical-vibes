package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.NotControllerTurn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerExtraTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "75")
public class LighthouseChronologist extends Card {

    public LighthouseChronologist() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{U}",
                List.of(PutCountersEffect.onSelf(CounterType.LEVEL)),
                "Level up {U} ({U}: Put a level counter on this. Level up only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(4, CounterType.LEVEL),
                        new NotCondition(Conditions.countersOnSourceAtLeast(7, CounterType.LEVEL)))),
                new SetBasePowerToughnessEffect(2, 4, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(7, CounterType.LEVEL),
                new SetBasePowerToughnessEffect(3, 5, Subjects.source())));
        addTrigger(Triggers.endStep(ActivePlayer.ANY), TriggerOptions.DEFAULT.withEventCondition(
                new AllOf(List.of(
                        new NotControllerTurn(),
                        Conditions.countersOnSourceAtLeast(7, CounterType.LEVEL)))),
                new ControllerExtraTurnEffect(1));
    }
}
