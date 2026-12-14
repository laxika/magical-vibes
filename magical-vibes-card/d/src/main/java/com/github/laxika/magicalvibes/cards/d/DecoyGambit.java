package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SourceControllerDrawsCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "C20", collectorNumber = "32")
public class DecoyGambit extends Card {

    public DecoyGambit() {
        setMultiTargetConstraint(MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER);
        setTargetControllersFixedAtCast(true);
        // Every controller chooses in turn order, then you draw, then the creatures return together (its ruling).
        target(TargetFilters.creatureAnOpponentControls(), 0, 99)
                .addSpellEffect(UnlessPaysEffect.forEach(Subjects.target(), Subjects.controllerOf(Subjects.target()),
                        new SourceControllerDrawsCost(1), ReturnToHandEffect::new).payingTogether());
    }
}
