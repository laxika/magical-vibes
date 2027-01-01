package com.github.laxika.magicalvibes.cards.q;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "XLN", collectorNumber = "29")
public class QueensCommission extends Card {

    public QueensCommission() {
        // Create two 1/1 white Vampire creature tokens with lifelink.
        addSpellEffect(CreateTokenEffect.creature("Vampire", 1, 1, CardColor.WHITE, CardSubtype.VAMPIRE).withAmount(2)
                .withKeywords(Keyword.LIFELINK));
    }
}
