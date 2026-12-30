package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ZNR", collectorNumber = "43")
public class TazeemRaptor extends Card {

    public TazeemRaptor() {
        // When this creature enters, you may return a land you control to its owner's hand.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                ReturnToHandEffect.oneChosenBy(Subjects.you(), new PermanentIsLandPredicate(), "a land you control"),
                "You may return a land you control to its owner's hand."
        ));
    }
}
