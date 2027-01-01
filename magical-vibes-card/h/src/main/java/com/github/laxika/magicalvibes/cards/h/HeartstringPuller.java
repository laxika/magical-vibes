package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "FRA", collectorNumber = "86")
public class HeartstringPuller extends Card {

    public HeartstringPuller() {
        // When this creature enters, create a 2/2 colorless Wizard Soldier creature token named Cadet.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Cadet", 2, 2, CardSubtype.WIZARD, CardSubtype.SOLDIER));
    }
}
