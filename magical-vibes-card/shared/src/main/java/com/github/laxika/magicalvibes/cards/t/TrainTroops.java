package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


public class TrainTroops extends Card {

    public TrainTroops() {
        addSpellEffect(CreateTokenEffect.creature("Knight", 2, 2, CardColor.WHITE, CardSubtype.KNIGHT).withAmount(2)
                .withKeywords(Keyword.VIGILANCE));
    }
}
