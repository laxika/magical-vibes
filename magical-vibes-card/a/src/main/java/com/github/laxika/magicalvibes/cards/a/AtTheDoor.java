package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


public class AtTheDoor extends Card {

    public AtTheDoor() {
        addSpellEffect(CreateTokenEffect.creature("Dwarf", 2, 2, CardColor.RED, CardSubtype.DWARF)
                .withAmount(new XValue()));
    }
}
