package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "DOM", collectorNumber = "180")
public class SporeSwarm extends Card {

    public SporeSwarm() {
        // Create three 1/1 green Saproling creature tokens.
        addSpellEffect(CreateTokenEffect.creature("Saproling", 1, 1, CardColor.GREEN, CardSubtype.SAPROLING)
                .withAmount(3));
    }
}
