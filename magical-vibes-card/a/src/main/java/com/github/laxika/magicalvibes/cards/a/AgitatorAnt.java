package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GoadTargetCreatureUntilNextTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCanHaveCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "NCC", collectorNumber = "263")
@CardRegistration(set = "MKC", collectorNumber = "145")
@CardRegistration(set = "C20", collectorNumber = "49")
@CardRegistration(set = "NEC", collectorNumber = "102")
public class AgitatorAnt extends Card {

    public AgitatorAnt() {
        // Every player chooses (or chooses none) before the counters are put; a creature that can't have them can't
        // be chosen, and one a replacement kept them from isn't goaded (its rulings).
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                ChoosePermanentsEffect.eachChoosesOne(Subjects.eachPlayer(),
                                Subjects.controlledBy(Subjects.eachPlayer(), new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentCanHaveCountersPredicate(CounterType.PLUS_ONE_PLUS_ONE)))),
                                "a creature to put two +1/+1 counters on")
                        .eachMayChooseNone(),
                new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.PLUS_ONE_PLUS_ONE, 2)
                        .placedByEachController(),
                GoadTargetCreatureUntilNextTurnEffect.ofCreaturesGivenCountersThisWay());
    }
}
