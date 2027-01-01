package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "MSH", collectorNumber = "134")
public class HireACrew extends Card {

    public HireACrew() {
        addSpellEffect(CreateTokenEffect.creature("Villain", 2, 1, CardColor.BLACK, CardSubtype.VILLAIN)
                .withKeywords(Keyword.MENACE));
        addSpellEffect(BoostEffect.creaturesYouControl(1, 0));
    }
}
