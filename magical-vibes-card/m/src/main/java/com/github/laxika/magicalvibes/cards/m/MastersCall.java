package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "MBS", collectorNumber = "13")
public class MastersCall extends Card {

    public MastersCall() {
        addSpellEffect(CreateTokenEffect.colorlessCreature("Myr", 1, 1, CardSubtype.MYR).withAmount(2)
                .withTypes(CardType.ARTIFACT));
    }
}
