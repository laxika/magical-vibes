package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "TDC", collectorNumber = "12")
@CardRegistration(set = "TDC", collectorNumber = "52")
public class AlignedHeart extends Card {

    public AlignedHeart() {
        CreateTokenEffect monkTokens = CreateTokenEffect.creature("Monk", 1, 1, CardColor.WHITE, CardSubtype.MONK)
                .withAmount(new CountersOnSource(CounterType.RALLY)).withKeywords(Keyword.PROWESS);

        addTrigger(Triggers.youCastSpell().nthThisTurn(2), PutCountersEffect.onSelf(CounterType.RALLY), monkTokens);
    }
}
