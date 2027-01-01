package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.c.CaetusSeaTyrantOfSegovia;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MOM", collectorNumber = "63")
public class InvasionOfSegovia extends Card {

    public InvasionOfSegovia() {
        setBackFaceCard(new CaetusSeaTyrantOfSegovia());
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Kraken", 1, 1, CardColor.BLUE, CardSubtype.KRAKEN).withAmount(2)
                        .withKeywords(Keyword.TRAMPLE));
    }

    @Override
    public String getBackFaceClassName() {
        return "CaetusSeaTyrantOfSegovia";
    }
}
