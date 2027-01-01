package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "TDM", collectorNumber = "30")
public class TeemingDragonstorm extends Card {

    public TeemingDragonstorm() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Soldier", 2, 2, CardColor.WHITE, CardSubtype.SOLDIER).withAmount(2));
        addTrigger(Triggers.enters(
                        new PermanentHasSubtypePredicate(CardSubtype.DRAGON),
                        ObjectRelation.YOU_CONTROL),
                ReturnToHandEffect.self());
    }
}
