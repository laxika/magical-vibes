package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.ControlledPermanentsEnterWithAdditionalCountersEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "OGW", collectorNumber = "30")
@CardRegistration(set = "PIO", collectorNumber = "323")
public class OathOfGideon extends Card {

    public OathOfGideon() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Kor Ally", 1, 1, CardColor.WHITE, CardSubtype.KOR, CardSubtype.ALLY)
                        .withAmount(2));
        addStaticEffect(new ControlledPermanentsEnterWithAdditionalCountersEffect(
                new PermanentIsPlaneswalkerPredicate(), CounterType.LOYALTY, 1));
    }
}
