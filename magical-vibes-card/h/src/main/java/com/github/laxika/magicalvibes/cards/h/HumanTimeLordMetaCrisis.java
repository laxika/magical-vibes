package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.NthChosenPower;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WHO", collectorNumber = "585")
public class HumanTimeLordMetaCrisis extends Card {

    public HumanTimeLordMetaCrisis() {
        addTrigger(Triggers.encounterThis(),
                ChoosePermanentsEffect.eachChoosesBetween(Subjects.eachPlayer(), 1, 2,
                        Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsCreaturePredicate()),
                        "one or two creatures"),
                CreateTokenCopyOfTargetPermanentEffect.of(Subjects.nthChosenByEach(1))
                        .except(CopyExceptions.notLegendary()).forController(Subjects.itsChooser()),
                new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE,
                        new NthChosenPower(2))
                        .placedByEachController()
                        .evaluatedForEach());
    }
}
