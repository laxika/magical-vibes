package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "BRO", collectorNumber = "15")
public class MassProduction extends Card {

    public MassProduction() {
        // Create four 1/1 colorless Soldier artifact creature tokens.
        addSpellEffect(CreateTokenEffect.colorlessCreature("Soldier", 1, 1, CardSubtype.SOLDIER).withAmount(4)
                .withTypes(CardType.ARTIFACT));
    }
}
