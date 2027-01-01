package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


public class HarriedDash extends Card {

    public HarriedDash() {
        addSpellEffect(CreateTokenEffect.creature("Rabbit", 1, 1, CardColor.WHITE, CardSubtype.RABBIT)
                .gainingUntilEndOfTurn(Keyword.HASTE));
    }
}
