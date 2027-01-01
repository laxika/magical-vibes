package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.a.AetherwingGoldenScaleFlagship;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MOM", collectorNumber = "234")
public class InvasionOfKaladesh extends Card {

    public InvasionOfKaladesh() {
        setBackFaceCard(new AetherwingGoldenScaleFlagship());

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Thopter", 1, 1, CardSubtype.THOPTER).withTypes(CardType.ARTIFACT)
                        .withKeywords(Keyword.FLYING));
    }

    @Override
    public String getBackFaceClassName() {
        return "AetherwingGoldenScaleFlagship";
    }
}
