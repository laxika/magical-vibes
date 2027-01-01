package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "KTK", collectorNumber = "26")
public class TakeUpArms extends Card {

    public TakeUpArms() {
        addSpellEffect(CreateTokenEffect.creature("Warrior", 1, 1, CardColor.WHITE, CardSubtype.WARRIOR).withAmount(3));
    }
}
