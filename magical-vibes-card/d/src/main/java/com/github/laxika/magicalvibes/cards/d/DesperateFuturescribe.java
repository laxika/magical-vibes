package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.ControllerScriedThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerSurveiledThisTurn;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "129")
public class DesperateFuturescribe extends Card {

    public DesperateFuturescribe() {
        // At the beginning of combat on your turn, another target creature you control gets
        // +1/+1 until end of turn. If you've scried or surveilled this turn, put a +1/+1 counter
        // on that creature instead.
        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentControlledBySourceControllerPredicate(),
                        new PermanentNotPredicate(new PermanentIsSourceCardPredicate())
                )),
                "Target must be another creature you control"
        )).addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                new ConditionalReplacementEffect(
                        new AnyOf(List.of(new ControllerScriedThisTurn(), new ControllerSurveiledThisTurn())),
                        BoostEffect.target(1, 1),
                        new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 1)));
    }
}
