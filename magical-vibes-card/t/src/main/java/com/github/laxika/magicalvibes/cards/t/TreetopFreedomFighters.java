package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "TLA", collectorNumber = "156")
public class TreetopFreedomFighters extends Card {

    public TreetopFreedomFighters() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Ally", 1, 1, CardColor.WHITE, CardSubtype.ALLY));
    }
}
