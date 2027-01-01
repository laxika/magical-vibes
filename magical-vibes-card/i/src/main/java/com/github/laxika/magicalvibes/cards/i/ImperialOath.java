package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;


@CardRegistration(set = "NEO", collectorNumber = "17")
public class ImperialOath extends Card {

    public ImperialOath() {
        addSpellEffect(CreateTokenEffect.creature("Samurai", 2, 2, CardColor.WHITE, CardSubtype.SAMURAI).withAmount(3)
                .withKeywords(Keyword.VIGILANCE));
        addSpellEffect(new ScryEffect(3));
    }
}
