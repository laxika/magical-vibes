package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.GrantBaseStatsToCounterBearersEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "ARB", collectorNumber = "2")
@CardRegistration(set = "NCC", collectorNumber = "329")
public class AvenMimeomancer extends Card {

    public AvenMimeomancer() {
        // At the beginning of your upkeep, you may put a feather counter on target creature.
        target(new PermanentPredicateTargetFilter(
                new PermanentIsCreaturePredicate(),
                "Target must be a creature."
        )).addTrigger(Triggers.upkeep(ActivePlayer.YOU), new MayEffect(
                com.github.laxika.magicalvibes.model.effect.SequenceEffect.of(
                        new PutCountersEffect(CounterType.FEATHER),
                        new ConditionalEffect(new HappenedThisWay(StepKind.PUT_COUNTERS),
                                new GrantBaseStatsToCounterBearersEffect(CounterType.FEATHER, 3, 1,
                                        Set.of(Keyword.FLYING)))),
                "Put a feather counter on target creature?"
        ));
    }
}
