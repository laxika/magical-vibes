package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "PCY", collectorNumber = "94")
public class KeldonFirebombers extends Card {

    public KeldonFirebombers() {
        // "All lands they control except for three": each keeps three of their choice, then all the rest go at once.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(), 3, Subjects.allLands(), "three lands"),
                new SacrificeSelfEffect(
                        Subjects.except(Subjects.allLands(), Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
    }
}
