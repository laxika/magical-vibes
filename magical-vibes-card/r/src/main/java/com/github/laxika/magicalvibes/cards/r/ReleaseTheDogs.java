package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "TDC", collectorNumber = "127")
public class ReleaseTheDogs extends Card {

    public ReleaseTheDogs() {
        // Create four 1/1 white Dog creature tokens.
        addSpellEffect(CreateTokenEffect.creature("Dog", 1, 1, CardColor.WHITE, CardSubtype.DOG).withAmount(4));
    }
}
