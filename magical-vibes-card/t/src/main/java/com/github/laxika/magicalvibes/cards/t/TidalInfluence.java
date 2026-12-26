package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.AnyPlayerControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAtLeastCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FEM", collectorNumber = "28")
@CardRegistration(set = "FEM", collectorNumber = "175")
public class TidalInfluence extends Card {

    public TidalInfluence() {
        // Cast this spell only if no permanents named Tidal Influence are on the battlefield.
        setCastCondition(new NotCondition(new AnyPlayerControlsPermanent(
                new PermanentNamedPredicate("Tidal Influence"))));
        addStaticEffect(new EnterWithCountersEffect(CounterType.TIDE, new Fixed(1)));
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), PutCountersEffect.onSelf(CounterType.TIDE));

        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(1, CounterType.TIDE),
                        new NotCondition(Conditions.countersOnSourceAtLeast(2, CounterType.TIDE)))),
                new StaticBoostEffect(-2, 0, Subjects.allCreatures(),
                        new PermanentColorInPredicate(Set.of(CardColor.BLUE)))));
        addStaticEffect(new ConditionalEffect(
                new AllOf(List.of(
                        Conditions.countersOnSourceAtLeast(3, CounterType.TIDE),
                        new NotCondition(Conditions.countersOnSourceAtLeast(4, CounterType.TIDE)))),
                new StaticBoostEffect(2, 0, Subjects.allCreatures(),
                        new PermanentColorInPredicate(Set.of(CardColor.BLUE)))));

        addTrigger(Triggers.sourceState(new PermanentHasAtLeastCountersPredicate(CounterType.TIDE, 4)),
                RemoveCountersEffect.allFromSelf(CounterType.TIDE));
    }
}
