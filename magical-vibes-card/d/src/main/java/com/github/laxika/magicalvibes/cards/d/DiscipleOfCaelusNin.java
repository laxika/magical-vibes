package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentsCantPhaseInEffect;
import com.github.laxika.magicalvibes.model.effect.PhaseOutEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BRC", collectorNumber = "21")
@CardRegistration(set = "BRC", collectorNumber = "41")
public class DiscipleOfCaelusNin extends Card {

    public DiscipleOfCaelusNin() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChoosePermanentsEffect.eachChoosesUpTo(Subjects.eachPlayer(), 5, Subjects.allPermanents(),
                                "up to five permanents")
                        .startingWith(ChoosePermanentsEffect.FirstChooser.YOU),
                new PhaseOutEffect(Subjects.except(Subjects.otherPermanents(), Subjects.thisWay(StepKind.CHOOSE))));
        addStaticEffect(new PermanentsCantPhaseInEffect());
    }
}
