package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "40K", collectorNumber = "52")
public class RoyalWarden extends Card {

    public RoyalWarden() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Necron Warrior", 2, 2, CardColor.BLACK,
                        CardSubtype.NECRON, CardSubtype.WARRIOR)
                        .withAmount(2).withTypes(CardType.ARTIFACT).tapped());
        addUnearth("{3}{B}");
    }
}
