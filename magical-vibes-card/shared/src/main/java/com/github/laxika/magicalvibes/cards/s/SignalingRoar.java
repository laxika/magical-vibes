package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleIntoLibraryEffect;


public class SignalingRoar extends Card {

    public SignalingRoar() {
        addSpellEffect(CreateTokenEffect.creature("Soldier", 2, 2, CardColor.WHITE, CardSubtype.SOLDIER));
        addSpellEffect(new ShuffleIntoLibraryEffect());
    }
}
