package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Retrace;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "EVE", collectorNumber = "3")
@CardRegistration(set = "MMA", collectorNumber = "9")
public class CennsEnlistment extends Card {

    public CennsEnlistment() {
        addSpellEffect(
                CreateTokenEffect.creature("Kithkin Soldier", 1, 1, CardColor.WHITE,
                        CardSubtype.KITHKIN, CardSubtype.SOLDIER)
                        .withAmount(2));
        addCastingOption(new Retrace());
    }
}
