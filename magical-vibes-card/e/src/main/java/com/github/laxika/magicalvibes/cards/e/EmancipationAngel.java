package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "AVR", collectorNumber = "19")
@CardRegistration(set = "DDQ", collectorNumber = "10")
@CardRegistration(set = "UMA", collectorNumber = "15")
public class EmancipationAngel extends Card {

    public EmancipationAngel() {
        // When this creature enters, return a permanent you control to its owner's hand.
        // Mandatory, non-targeted resolution-time choice; this creature itself is a legal choice.
        addTrigger(Triggers.enters(ObjectRelation.THIS), ReturnToHandEffect.oneChosenBy(Subjects.you(),
                new PermanentTruePredicate(), "a permanent you control"));
    }
}
