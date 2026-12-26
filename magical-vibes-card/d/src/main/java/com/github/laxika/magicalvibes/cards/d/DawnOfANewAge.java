package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "HOC", collectorNumber = "13")
@CardRegistration(set = "HOC", collectorNumber = "53")
@CardRegistration(set = "HOC", collectorNumber = "162")
public class DawnOfANewAge extends Card {

    public DawnOfANewAge() {
        addStaticEffect(new EnterWithCountersEffect(
                CounterType.HOPE,
                new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER)));

        addTrigger(Triggers.endStep(ActivePlayer.YOU), SequenceEffect.of(
                new ConditionalEffect(
                        Conditions.countersOnSourceAtLeast(1, CounterType.HOPE),
                        SequenceEffect.of(
                                RemoveCountersEffect.fromSelf(CounterType.HOPE, 1),
                                new DrawCardEffect())),
                new ConditionalEffect(
                        new NotCondition(Conditions.countersOnSourceAtLeast(1, CounterType.HOPE)),
                        SequenceEffect.of(new SacrificeSelfEffect(), new GainLifeEffect(4)))));
    }
}
