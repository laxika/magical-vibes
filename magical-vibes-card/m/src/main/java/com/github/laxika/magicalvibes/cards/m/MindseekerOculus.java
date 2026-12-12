package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "33")
public class MindseekerOculus extends Card {

    public MindseekerOculus() {
        // When this creature enters, empower Jace 4.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(4));
    }
}
