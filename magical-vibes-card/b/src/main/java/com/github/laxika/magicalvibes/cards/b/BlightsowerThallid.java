package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


public class BlightsowerThallid extends Card {

    public BlightsowerThallid() {
        addTrigger(Triggers.transformsToBackFace(ObjectRelation.THIS), phyrexianSaproling());
        addTrigger(Triggers.dies(ObjectRelation.THIS), phyrexianSaproling());
    }

    private static CreateTokenEffect phyrexianSaproling() {
        return CreateTokenEffect.creature("Phyrexian Saproling", 1, 1, CardColor.GREEN,
                CardSubtype.PHYREXIAN, CardSubtype.SAPROLING);
    }
}
