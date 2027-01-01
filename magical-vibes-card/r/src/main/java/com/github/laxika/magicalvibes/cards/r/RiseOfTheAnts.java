package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;


@CardRegistration(set = "MID", collectorNumber = "196")
@CardRegistration(set = "DBL", collectorNumber = "196")
public class RiseOfTheAnts extends Card {

    public RiseOfTheAnts() {
        addSpellEffect(CreateTokenEffect.creature("Insect", 3, 3, CardColor.GREEN, CardSubtype.INSECT).withAmount(2));
        addSpellEffect(new GainLifeEffect(2));
        addCastingOption(new FlashbackCast("{6}{G}{G}"));
    }
}
