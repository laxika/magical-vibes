package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.t.TeferiAkosaOfZhalfir;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "239")
public class InvasionOfNewPhyrexia extends Card {

    public InvasionOfNewPhyrexia() {
        setBackFaceCard(new TeferiAkosaOfZhalfir());

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Knight", 2, 2, List.of(CardColor.WHITE, CardColor.BLUE), CardSubtype.KNIGHT)
                        .withAmount(new XValue()).withKeywords(Keyword.VIGILANCE));
    }

    @Override
    public String getBackFaceClassName() {
        return "TeferiAkosaOfZhalfir";
    }
}
