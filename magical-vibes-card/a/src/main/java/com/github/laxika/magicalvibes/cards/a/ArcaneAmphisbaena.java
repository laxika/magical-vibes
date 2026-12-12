package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "97")
public class ArcaneAmphisbaena extends Card {

    public ArcaneAmphisbaena() {
        // When this creature enters, empower Jace 2.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(2));
    }
}
