package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.Devotion;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "THB", collectorNumber = "33")
public class ReverentHoplite extends Card {

    public ReverentHoplite() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Human Soldier", 1, 1, CardColor.WHITE,
                        CardSubtype.HUMAN, CardSubtype.SOLDIER)
                        .withAmount(new Devotion(ManaColor.WHITE)));
    }
}
