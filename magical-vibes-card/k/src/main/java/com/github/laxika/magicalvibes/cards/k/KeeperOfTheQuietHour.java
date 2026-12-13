package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "171")
public class KeeperOfTheQuietHour extends Card {

    public KeeperOfTheQuietHour() {
        // When this creature enters, empower Jace 2.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(2));
    }
}
