package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "SOK", collectorNumber = "97")
public class FeralLightning extends Card {

    public FeralLightning() {
        addSpellEffect(CreateTokenEffect.creature("Elemental", 3, 1, CardColor.RED, CardSubtype.ELEMENTAL).withAmount(3)
                .withKeywords(Keyword.HASTE).exiledAtNextEndStep());
    }
}
