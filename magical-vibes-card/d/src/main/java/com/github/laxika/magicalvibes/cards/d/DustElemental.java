package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "PLC", collectorNumber = "5")
public class DustElemental extends Card {

    public DustElemental() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ReturnToHandEffect.chosen(ChoosePermanentsEffect.exactly(3, Subjects.creaturesYouControl(),
                        "three creatures you control to return")));
    }
}
