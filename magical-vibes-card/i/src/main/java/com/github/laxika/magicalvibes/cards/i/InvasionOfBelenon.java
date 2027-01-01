package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.b.BelenonWarAnthem;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "20")
public class InvasionOfBelenon extends Card {

    public InvasionOfBelenon() {
        setBackFaceCard(new BelenonWarAnthem());
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Knight", 2, 2, List.of(CardColor.WHITE, CardColor.BLUE), CardSubtype.KNIGHT)
                        .withKeywords(Keyword.VIGILANCE));
    }

    @Override
    public String getBackFaceClassName() {
        return "BelenonWarAnthem";
    }
}
