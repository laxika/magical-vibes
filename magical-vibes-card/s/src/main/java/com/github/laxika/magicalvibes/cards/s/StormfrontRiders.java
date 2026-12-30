package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "PLC", collectorNumber = "20")
@CardRegistration(set = "DDF", collectorNumber = "17")
@CardRegistration(set = "TSR", collectorNumber = "46")
public class StormfrontRiders extends Card {

    public StormfrontRiders() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ReturnToHandEffect.chosen(ChoosePermanentsEffect.exactly(2, Subjects.creaturesYouControl(),
                        "two creatures you control to return")));
        addTrigger(Triggers.putIntoHandFrom(Zone.BATTLEFIELD, Triggers.CREATURE, ObjectRelation.YOU_OWN),
                CreateTokenEffect.whiteSoldier(1));
    }
}
