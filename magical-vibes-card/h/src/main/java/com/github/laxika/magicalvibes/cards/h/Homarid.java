package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAtLeastCountersPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;

import java.util.List;

@CardRegistration(set = "FEM", collectorNumber = "19a")
@CardRegistration(set = "FEM", collectorNumber = "19b")
@CardRegistration(set = "FEM", collectorNumber = "19c")
@CardRegistration(set = "FEM", collectorNumber = "19d")
public class Homarid extends Card {

    public Homarid() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.TIDE, new Fixed(1)));
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), PutCountersEffect.onSelf(CounterType.TIDE));

        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(1, CounterType.TIDE),
                        new NotCondition(Conditions.countersOnSourceAtLeast(2, CounterType.TIDE)))),
                new StaticBoostEffect(-1, -1, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(3, CounterType.TIDE),
                        new NotCondition(Conditions.countersOnSourceAtLeast(4, CounterType.TIDE)))),
                new StaticBoostEffect(1, 1, Subjects.source())));

        addTrigger(Triggers.sourceState(new PermanentHasAtLeastCountersPredicate(CounterType.TIDE, 4)),
                RemoveCountersEffect.allFromSelf(CounterType.TIDE));
    }
}
