package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "MID", collectorNumber = "198")
@CardRegistration(set = "DBL", collectorNumber = "198")
public class ShadowbeastSighting extends Card {

    public ShadowbeastSighting() {
        addSpellEffect(CreateTokenEffect.creature("Beast", 4, 4, CardColor.GREEN, CardSubtype.BEAST));
        addCastingOption(new FlashbackCast("{6}{G}"));
    }
}
