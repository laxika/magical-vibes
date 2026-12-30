package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "MIC", collectorNumber = "5")
@CardRegistration(set = "MIC", collectorNumber = "43")
public class CelestialJudgment extends Card {

    public CelestialJudgment() {
        addSpellEffect(ChoosePermanentsEffect.oneForEachDifferent(
                ChoosePermanentsEffect.Different.POWER, Subjects.allCreatures(), "a creature"));
        addSpellEffect(DestroyTargetPermanentEffect.sparing(
                new PermanentIsCreaturePredicate(), Subjects.thisWay(StepKind.CHOOSE)));
    }
}
