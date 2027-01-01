package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "KTK", collectorNumber = "191")
public class PonybackBrigade extends Card {

    public PonybackBrigade() {
        CreateTokenEffect goblins = CreateTokenEffect.creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN)
                .withAmount(3);
        addTrigger(Triggers.enters(ObjectRelation.THIS), goblins);
        addMorph("{2}{R}{W}{B}");
        addTrigger(Triggers.turnedFaceUp(null, ObjectRelation.THIS), goblins);
    }
}
