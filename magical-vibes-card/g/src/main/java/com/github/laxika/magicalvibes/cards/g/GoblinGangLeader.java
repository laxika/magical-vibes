package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "XANA", collectorNumber = "40")
@CardRegistration(set = "ANB", collectorNumber = "70")
@CardRegistration(set = "MB2", collectorNumber = "144")
public class GoblinGangLeader extends Card {

    public GoblinGangLeader() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN).withAmount(2));
    }
}
