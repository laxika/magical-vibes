package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.FightEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FDN", collectorNumber = "211")
@CardRegistration(set = "GRN", collectorNumber = "121")
@CardRegistration(set = "ANB", collectorNumber = "89")
public class AffectionateIndrik extends Card {

    public AffectionateIndrik() {
        // When this creature enters, you may have it fight target creature you don't control.
        target(TargetFilters.creatureAnOpponentControls())
                .addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                        FightEffect.fightsTarget(Subjects.triggeringOrSource()),
                        "Have it fight target creature you don't control?"
                ));
    }
}
