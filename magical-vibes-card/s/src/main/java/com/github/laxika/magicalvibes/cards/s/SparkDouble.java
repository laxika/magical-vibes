package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect.When;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;

import java.util.List;

@CardRegistration(set = "WAR", collectorNumber = "68")
@CardRegistration(set = "RVR", collectorNumber = "62")
@CardRegistration(set = "MSC", collectorNumber = "279")
@CardRegistration(set = "MSC", collectorNumber = "337")
public class SparkDouble extends Card {

    public SparkDouble() {
        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentAllOfPredicate(List.of(
                        new PermanentAnyOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentIsPlaneswalkerPredicate()
                        )),
                        new PermanentControlledBySourceControllerPredicate()
                )), "creature or planeswalker you control")
                .except(CopyExceptions.notLegendary())
                .withCountersWhen(When.COPY_IS_CREATURE, CounterType.PLUS_ONE_PLUS_ONE, 1)
                .withCountersWhen(When.COPY_IS_PLANESWALKER, CounterType.LOYALTY, 1));
    }
}
