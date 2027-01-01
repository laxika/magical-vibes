package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "FRA", collectorNumber = "98")
public class BestialIncursion extends Card {

    public BestialIncursion() {
        addSpellEffect(CreateTokenEffect.creature("Beast", 4, 4, CardColor.GREEN, CardSubtype.BEAST)
                .withKeywords(Keyword.TRAMPLE));
        addCastingOption(new FlashbackCast("{5}{G}"));
    }
}
