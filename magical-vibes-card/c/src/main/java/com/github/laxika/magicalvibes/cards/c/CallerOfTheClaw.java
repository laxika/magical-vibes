package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.NontokenCreaturesPutIntoOwnGraveyardThisTurn;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "LGN", collectorNumber = "121")
@CardRegistration(set = "C15", collectorNumber = "177")
public class CallerOfTheClaw extends Card {

    public CallerOfTheClaw() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Bear", 2, 2, CardColor.GREEN, CardSubtype.BEAR)
                        .withAmount(new NontokenCreaturesPutIntoOwnGraveyardThisTurn()));
    }
}
