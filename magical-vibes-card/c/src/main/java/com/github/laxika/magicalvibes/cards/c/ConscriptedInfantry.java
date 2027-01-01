package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "BRO", collectorNumber = "129")
public class ConscriptedInfantry extends Card {

    public ConscriptedInfantry() {
        // When this creature dies, create a 1/1 colorless Soldier artifact creature token.
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Soldier", 1, 1, CardSubtype.SOLDIER).withTypes(CardType.ARTIFACT));
    }
}
