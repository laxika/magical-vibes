package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Retrace;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "EVE", collectorNumber = "75")
public class SavageConception extends Card {

    public SavageConception() {
        addSpellEffect(CreateTokenEffect.creature("Beast", 3, 3, CardColor.GREEN, CardSubtype.BEAST));
        addCastingOption(new Retrace());
    }
}
