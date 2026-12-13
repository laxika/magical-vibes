package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.AddOnePlusOneCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "209")
public class YoshimaruBelovedCompanion extends Card {

    public YoshimaruBelovedCompanion() {
        // If one or more +1/+1 counters would be put on a creature you control, that many plus one
        // +1/+1 counters are put on it instead.
        addStaticEffect(new AddOnePlusOneCountersEffect());

        // {6}: Put a +1/+1 counter on target legendary creature.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{6}",
                List.of(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 1)),
                "{6}: Put a +1/+1 counter on target legendary creature.",
                new PermanentPredicateTargetFilter(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY))),
                        "Target must be a legendary creature")
        ));
    }
}
