package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "BLB", collectorNumber = "16")
@CardRegistration(set = "SOA", collectorNumber = "6")
public class HopToIt extends Card {

    public HopToIt() {
        addSpellEffect(CreateTokenEffect.creature("Rabbit", 1, 1, CardColor.WHITE, CardSubtype.RABBIT).withAmount(3));
    }
}
