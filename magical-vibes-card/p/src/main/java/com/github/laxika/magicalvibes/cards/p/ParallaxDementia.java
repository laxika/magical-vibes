package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "NEM", collectorNumber = "62")
public class ParallaxDementia extends Card {

    public ParallaxDementia() {
        target(TargetFilters.creature())
                .addStaticEffect(new EnterWithCountersEffect(CounterType.FADE, new Fixed(1)))
                .addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                        RemoveCountersEffect.fromSelf(CounterType.FADE, 1),
                        new ConditionalEffect(new NotCondition(HappenedThisWay.removedCounters()), new SacrificeSelfEffect()))
                .addStaticEffect(new StaticBoostEffect(3, 2, Subjects.attachedCreature()))
                .addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS),
                        new DestroyTargetPermanentEffect(Subjects.attached(), true));
    }
}
