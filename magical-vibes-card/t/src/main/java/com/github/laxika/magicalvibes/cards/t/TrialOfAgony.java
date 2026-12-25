package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "DSK", collectorNumber = "159")
public class TrialOfAgony extends Card {

    public TrialOfAgony() {
        // Choose two target creatures controlled by the same opponent. That player chooses one of those creatures.
        // Trial of Agony deals 5 damage to that creature, and the other can't block this turn. With one target left
        // legal, that creature is chosen (its ruling).
        target(TargetFilters.creatureAnOpponentControls())
                .addSpellEffect(ChoosePermanentsEffect.exactly(1, Subjects.allTargets(),
                                "a creature to be dealt 5 damage; the other can't block this turn")
                        .chosenBy(Subjects.controllerOf(Subjects.allTargets())))
                .addSpellEffect(DealDamageEffect.to(Subjects.thisWay(StepKind.CHOOSE), 5))
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(),
                        Subjects.except(Subjects.allTargets(), Subjects.thisWay(StepKind.CHOOSE))));
        target(TargetFilters.creatureAnOpponentControls());
        setMultiTargetConstraint(MultiTargetConstraint.CONTROLLED_BY_FIRST_TARGET);
    }
}
