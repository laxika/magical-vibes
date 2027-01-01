package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "SOM", collectorNumber = "115")
@CardRegistration(set = "ONC", collectorNumber = "106")
public class CarrionCall extends Card {

    public CarrionCall() {
        addSpellEffect(
                CreateTokenEffect.creature("Phyrexian Insect", 1, 1, CardColor.GREEN,
                        CardSubtype.PHYREXIAN, CardSubtype.INSECT)
                        .withAmount(2).withKeywords(Keyword.INFECT));
    }
}
