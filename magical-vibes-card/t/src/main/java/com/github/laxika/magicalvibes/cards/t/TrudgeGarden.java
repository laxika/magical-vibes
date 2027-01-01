package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "SOC", collectorNumber = "290")
@CardRegistration(set = "C21", collectorNumber = "69")
public class TrudgeGarden extends Card {

    public TrudgeGarden() {
        addTrigger(Triggers.youGainLife(), UnlessPaysEffect.youMayPay("{2}",
                CreateTokenEffect.creature("Fungus Beast", 4, 4, CardColor.GREEN, CardSubtype.FUNGUS, CardSubtype.BEAST)
                        .withKeywords(Keyword.TRAMPLE)).withPrompt("Pay {2} to create a 4/4 green Fungus Beast creature token with trample?"));
    }
}
