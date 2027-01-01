package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "GRN", collectorNumber = "188")
@CardRegistration(set = "NCC", collectorNumber = "346")
@CardRegistration(set = "SCD", collectorNumber = "236")
public class MarchOfTheMultitudes extends Card {

    public MarchOfTheMultitudes() {
        addSpellEffect(CreateTokenEffect.creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER)
                .withAmount(new XValue()).withKeywords(Keyword.LIFELINK));
    }
}
