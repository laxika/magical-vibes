package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "JOU", collectorNumber = "155")
public class RevelOfTheFallenGod extends Card {

    public RevelOfTheFallenGod() {
        // Create four 2/2 red and green Satyr creature tokens with haste.
        addSpellEffect(
                CreateTokenEffect.creature("Satyr", 2, 2, List.of(CardColor.RED, CardColor.GREEN), CardSubtype.SATYR)
                        .withAmount(4).withKeywords(Keyword.HASTE));
    }
}
