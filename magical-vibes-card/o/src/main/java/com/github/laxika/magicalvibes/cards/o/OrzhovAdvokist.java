package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreaturesCantAttackControllerUntilNextTurnEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCanHaveCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "C21", collectorNumber = "99")
@CardRegistration(set = "NCC", collectorNumber = "207")
@CardRegistration(set = "MKC", collectorNumber = "77")
@CardRegistration(set = "MIC", collectorNumber = "91")
@CardRegistration(set = "C16", collectorNumber = "3")
@CardRegistration(set = "CM2", collectorNumber = "34")
public class OrzhovAdvokist extends Card {

    public OrzhovAdvokist() {
        // Every player chooses (or chooses none) before any counters are put (its rulings).
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                ChoosePermanentsEffect.eachChoosesOne(Subjects.eachPlayer(),
                                Subjects.controlledBy(Subjects.eachPlayer(), new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentCanHaveCountersPredicate(CounterType.PLUS_ONE_PLUS_ONE)))),
                                "a creature to put two +1/+1 counters on")
                        .eachMayChooseNone(),
                new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.PLUS_ONE_PLUS_ONE, 2)
                        .placedByEachController(),
                new CreaturesCantAttackControllerUntilNextTurnEffect(Subjects.playersThisWay(StepKind.PUT_COUNTERS),
                        Subjects.you(), true, Duration.UNTIL_YOUR_NEXT_TURN));
    }
}
