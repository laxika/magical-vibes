package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "XLN", collectorNumber = "219")
@CardRegistration(set = "2X2", collectorNumber = "190")
public class CallToTheFeast extends Card {

    public CallToTheFeast() {
        // Create three 1/1 white Vampire creature tokens with lifelink.
        addSpellEffect(CreateTokenEffect.creature("Vampire", 1, 1, CardColor.WHITE, CardSubtype.VAMPIRE).withAmount(3)
                .withKeywords(Keyword.LIFELINK));
    }
}
