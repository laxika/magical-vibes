package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MID", collectorNumber = "14")
@CardRegistration(set = "DBL", collectorNumber = "14")
public class ClarionCathars extends Card {

    public ClarionCathars() {
        // When this creature enters, create a 1/1 white Human creature token.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Human", 1, 1, CardColor.WHITE, CardSubtype.HUMAN));
    }
}
