package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


public class BringBack extends Card {

    public BringBack() {
        addSpellEffect(CreateTokenEffect.creature("Human", 1, 1, CardColor.WHITE, CardSubtype.HUMAN).withAmount(2));
    }
}
