package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "STH", collectorNumber = "53")
@CardRegistration(set = "TPR", collectorNumber = "83")
public class Cannibalize extends Card {

    public Cannibalize() {
        target(TargetFilters.creature())
                .addSpellEffect(ChoosePermanentsEffect.exactly(1, Subjects.allTargets(),
                        "a creature to exile; the other gets two +1/+1 counters"))
                .addSpellEffect(new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)))
                .addSpellEffect(new PutCountersEffect(
                        Subjects.except(Subjects.allTargets(), Subjects.thisWay(StepKind.CHOOSE)),
                        CounterType.PLUS_ONE_PLUS_ONE, 2));
        target(TargetFilters.creature());
        setMultiTargetConstraint(MultiTargetConstraint.CONTROLLED_BY_FIRST_TARGET);
    }
}
