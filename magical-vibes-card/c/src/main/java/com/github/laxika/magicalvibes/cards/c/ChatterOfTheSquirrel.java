package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "ODY", collectorNumber = "233")
@CardRegistration(set = "SLD", collectorNumber = "195")
@CardRegistration(set = "2XM", collectorNumber = "157")
public class ChatterOfTheSquirrel extends Card {

    public ChatterOfTheSquirrel() {
        addSpellEffect(CreateTokenEffect.creature("Squirrel", 1, 1, CardColor.GREEN, CardSubtype.SQUIRREL));
        addCastingOption(new FlashbackCast("{1}{G}"));
    }
}
