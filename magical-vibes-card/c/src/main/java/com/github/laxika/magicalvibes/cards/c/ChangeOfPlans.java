package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PhaseOutEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.DrawDiscardAndConniveEffect;

@CardRegistration(set = "NCC", collectorNumber = "24")
@CardRegistration(set = "NCC", collectorNumber = "125")
public class ChangeOfPlans extends Card {

    public ChangeOfPlans() {
        targetExactlyX(TargetFilters.creatureYouControl(), Integer.MAX_VALUE)
                .addSpellEffect(DrawDiscardAndConniveEffect.of(Subjects.target()))
                .addSpellEffect(ChoosePermanentsEffect.anyNumber(Subjects.allTargets(), "any number of them to phase out"))
                .addSpellEffect(new PhaseOutEffect(Subjects.thisWay(StepKind.CHOOSE)));
    }
}
