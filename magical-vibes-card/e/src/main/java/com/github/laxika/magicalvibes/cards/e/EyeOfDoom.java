package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "C13", collectorNumber = "243")
public class EyeOfDoom extends Card {

    public EyeOfDoom() {
        // Each player in APNAP order chooses any nonland permanent, knowing the earlier choices, then the counters are
        // put on all of them at once; a permanent two players chose gets one from each (its rulings).
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChoosePermanentsEffect.eachChoosesOneOf(Subjects.eachPlayer(),
                        Subjects.controlledBy(Subjects.eachPlayer(),
                                new PermanentNotPredicate(new PermanentIsLandPredicate())),
                        "a nonland permanent to put a doom counter on"),
                new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.DOOM,
                        AmountThisWay.timesChosen()));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(
                        new SacrificeSelfCost(),
                        DestroyTargetPermanentEffect.all(new PermanentHasCountersPredicate(CounterType.DOOM))
                ),
                "{2}, {T}, Sacrifice this artifact: Destroy each permanent with a doom counter on it."
        ));
    }
}
