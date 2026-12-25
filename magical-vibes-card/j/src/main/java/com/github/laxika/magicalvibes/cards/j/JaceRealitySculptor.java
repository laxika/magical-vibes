package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.PermanentCounterSum;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterGlobalTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "216")
public class JaceRealitySculptor extends Card {

    public JaceRealitySculptor() {
        // +1: Empower Jace X, where X is the number of Islands you control.
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new EmpowerJaceEffect(new PermanentCount(
                        new PermanentHasSubtypePredicate(CardSubtype.ISLAND), CountScope.CONTROLLER))),
                "+1: Empower Jace X, where X is the number of Islands you control."
        ));

        // −3: Until your next turn, whenever a creature attacks you or a planeswalker you control,
        // it gets -5/-0 until end of turn.
        addActivatedAbility(new ActivatedAbility(
                -3,
                List.of(RegisterGlobalTriggeredAbilityEffect.untilYourNextTurn(new TriggeredAbility(
                        Triggers.creatureAttacksYouOrYourPlaneswalker(),
                        BoostEffect.of(Subjects.triggering(), -5, 0)))),
                "−3: Until your next turn, whenever a creature attacks you or a planeswalker you control, "
                        + "it gets -5/-0 until end of turn."
        ));

        // 0: Exile all but the bottom card of each opponent's library. Activate only if there are
        // twenty-five or more loyalty counters among Jaces you control.
        addActivatedAbility(new ActivatedAbility(
                0,
                List.of(ExileTopCardOfOwnLibraryEffect.allButBottom(Subjects.eachOpponent(), 1)),
                "0: Exile all but the bottom card of each opponent's library. Activate only if there are "
                        + "twenty-five or more loyalty counters among Jaces you control."
        ).withActivationCondition(
                AmountComparison.atLeast(new PermanentCounterSum(
                        CounterType.LOYALTY, new PermanentHasSubtypePredicate(CardSubtype.JACE),
                                CountScope.CONTROLLER), 25),
                "there are twenty-five or more loyalty counters among Jaces you control"));
    }
}
