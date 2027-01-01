package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeChosenCreatureTypeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "SCG", collectorNumber = "141")
public class ProteusMachine extends Card {

    public ProteusMachine() {
        addMorph("{0}");
        addTrigger(Triggers.turnedFaceUp(null, ObjectRelation.THIS),
                ChooseSubtypeAtResolutionEffect.creatureType(),
                new BecomeChosenCreatureTypeEffect(Subjects.source(), false, Duration.PERMANENT));
    }
}
