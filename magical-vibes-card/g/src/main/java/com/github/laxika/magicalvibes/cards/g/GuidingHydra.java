package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "11")
public class GuidingHydra extends Card {

    public GuidingHydra() {
        // This creature enters with X +1/+1 counters on it.
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new XValue()));

        // At the beginning of combat on your turn, you may remove a +1/+1 counter from this creature.
        // If you do, put a +1/+1 counter on each other creature you control.
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                new MayEffect(
                        SequenceEffect.of(
                                RemoveCountersEffect.fromSelf(CounterType.PLUS_ONE_PLUS_ONE, 1),
                                new ConditionalEffect(HappenedThisWay.removedCounters(),
                                        PutCountersEffect.onEachYouControl(CounterType.PLUS_ONE_PLUS_ONE, 1,
                                                new PermanentAllOfPredicate(List.of(
                                                        new PermanentIsCreaturePredicate(),
                                                        new PermanentNotPredicate(new PermanentIsSourceCardPredicate())))))),
                        "Remove a +1/+1 counter from Guiding Hydra to put a +1/+1 counter on each other creature you control?"));
    }
}
