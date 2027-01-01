package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


public class ArdenvaleFealty extends Card {

    public ArdenvaleFealty() {
        addSpellEffect(CreateTokenEffect.creature("Knight", 2, 2, CardColor.WHITE, CardSubtype.KNIGHT)
                .withKeywords(Keyword.VIGILANCE));
    }
}
