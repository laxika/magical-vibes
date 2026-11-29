package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "NEM", collectorNumber = "116")
public class SkyshroudBehemoth extends Card {

    public SkyshroudBehemoth() {
        addStaticEffect(new EntersTappedEffect());
        addStaticEffect(new EnterWithCountersEffect(CounterType.FADE, new Fixed(2)));
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                RemoveCountersEffect.fromSelf(CounterType.FADE, 1),
                new ConditionalEffect(new NotCondition(HappenedThisWay.removedCounters()), new SacrificeSelfEffect()));
    }
}
