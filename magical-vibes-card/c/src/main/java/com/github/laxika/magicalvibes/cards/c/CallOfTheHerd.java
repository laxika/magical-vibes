package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "ODY", collectorNumber = "231")
@CardRegistration(set = "TSB", collectorNumber = "74")
@CardRegistration(set = "MM3", collectorNumber = "121")
@CardRegistration(set = "DDS", collectorNumber = "44")
@CardRegistration(set = "DMR", collectorNumber = "153")
public class CallOfTheHerd extends Card {

    public CallOfTheHerd() {
        addSpellEffect(CreateTokenEffect.creature("Elephant", 3, 3, CardColor.GREEN, CardSubtype.ELEPHANT));
        addCastingOption(new FlashbackCast("{3}{G}"));
    }
}
