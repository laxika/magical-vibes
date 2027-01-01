package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


public class WelcomeHome extends Card {

    public WelcomeHome() {
        addSpellEffect(CreateTokenEffect.creature("Bear", 2, 2, CardColor.GREEN, CardSubtype.BEAR).withAmount(3));
    }
}
