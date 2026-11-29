package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "NEM", collectorNumber = "76")
public class AncientHydra extends Card {

    public AncientHydra() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.FADE, new Fixed(5)));

        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                RemoveCountersEffect.fromSelf(CounterType.FADE, 1),
                new ConditionalEffect(new NotCondition(HappenedThisWay.removedCounters()), new SacrificeSelfEffect()));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(
                        new RemoveCounterFromSourceCost(1, CounterType.FADE),
                        DealDamageEffect.toAnyTarget(1)
                ),
                "{1}, Remove a fade counter from Ancient Hydra: It deals 1 damage to any target."
        ));
    }
}
