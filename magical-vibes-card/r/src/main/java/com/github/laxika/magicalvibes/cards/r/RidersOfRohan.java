package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "LTC", collectorNumber = "67")
@CardRegistration(set = "LTC", collectorNumber = "148")
@CardRegistration(set = "LTC", collectorNumber = "474")
public class RidersOfRohan extends Card {

    public RidersOfRohan() {
        addCastingOption(new AlternateHandCast("{4}{R}{W}"));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Human Knight", 2, 2, CardColor.RED, CardSubtype.HUMAN, CardSubtype.KNIGHT)
                        .withAmount(2).withKeywords(Keyword.TRAMPLE, Keyword.HASTE));
    }
}
