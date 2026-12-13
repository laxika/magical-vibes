package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.RemoveUpToCountersFromAllPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "233")
public class MabelBitterRecluse extends Card {

    private static final PermanentPredicate CREATURE_OR_PLANESWALKER = new PermanentAnyOfPredicate(List.of(
            new PermanentIsCreaturePredicate(), new PermanentIsPlaneswalkerPredicate()));

    private static final PermanentPredicate ANOTHER_CREATURE_OR_PLANESWALKER = new PermanentAllOfPredicate(List.of(
            CREATURE_OR_PLANESWALKER, new PermanentNotPredicate(new PermanentIsSourceCardPredicate())));

    public MabelBitterRecluse() {
        // When Mabel enters, remove up to three counters from another target creature or planeswalker.
        target(new PermanentPredicateTargetFilter(
                ANOTHER_CREATURE_OR_PLANESWALKER, "Target must be another creature or planeswalker"))
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        new RemoveUpToCountersFromAllPermanentsEffect(CounterType.ANY, 3, Subjects.target())
                                .matchingTarget(CREATURE_OR_PLANESWALKER));
    }
}
