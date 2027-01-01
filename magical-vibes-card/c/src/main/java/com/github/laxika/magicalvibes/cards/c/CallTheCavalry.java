package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "DOM", collectorNumber = "9")
@CardRegistration(set = "GNT", collectorNumber = "10")
public class CallTheCavalry extends Card {

    public CallTheCavalry() {
        addSpellEffect(CreateTokenEffect.creature("Knight", 2, 2, CardColor.WHITE, CardSubtype.KNIGHT).withAmount(2)
                .withKeywords(Keyword.VIGILANCE));
    }
}
