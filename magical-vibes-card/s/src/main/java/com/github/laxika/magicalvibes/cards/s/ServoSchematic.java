package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "AER", collectorNumber = "176")
@CardRegistration(set = "KLR", collectorNumber = "270")
@CardRegistration(set = "BRC", collectorNumber = "158")
public class ServoSchematic extends Card {

    public ServoSchematic() {
        CreateTokenEffect servo = CreateTokenEffect.colorlessCreature("Servo", 1, 1, CardSubtype.SERVO)
                .withTypes(CardType.ARTIFACT);
        addTrigger(Triggers.enters(ObjectRelation.THIS), servo);
        addTrigger(Triggers.putIntoGraveyardFrom(Zone.BATTLEFIELD, ObjectRelation.THIS), servo);
    }
}
