package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "SCG", collectorNumber = "8")
@CardRegistration(set = "VMA", collectorNumber = "22")
@CardRegistration(set = "DDO", collectorNumber = "7")
@CardRegistration(set = "A25", collectorNumber = "11")
@CardRegistration(set = "C14", collectorNumber = "70")
@CardRegistration(set = "C20", collectorNumber = "85")
public class DecreeOfJustice extends Card {

    public DecreeOfJustice() {
        addSpellEffect(CreateTokenEffect.creature("Angel", 4, 4, CardColor.WHITE, CardSubtype.ANGEL)
                .withAmount(new XValue()).withKeywords(Keyword.FLYING));

        addTrigger(Triggers.youCycleThisCard(), UnlessPaysEffect.youMayPayX("{X}", CreateTokenEffect.whiteSoldier(new XValue())));
        addCycling("{2}{W}");
    }
}
