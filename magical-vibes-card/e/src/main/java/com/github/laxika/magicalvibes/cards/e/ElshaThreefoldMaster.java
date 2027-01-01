package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "TDC", collectorNumber = "2")
public class ElshaThreefoldMaster extends Card {

    public ElshaThreefoldMaster() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                CreateTokenEffect.creature("Monk", 1, 1, CardColor.WHITE, CardSubtype.MONK).withAmount(new EventValue())
                        .withKeywords(Keyword.PROWESS));
    }
}
