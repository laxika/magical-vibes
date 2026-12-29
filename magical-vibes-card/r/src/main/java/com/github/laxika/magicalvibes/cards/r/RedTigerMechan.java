package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "EOE", collectorNumber = "154")
public class RedTigerMechan extends Card {

    public RedTigerMechan() {
        addCastingOption(new AlternateHandCast("{1}{R}"));
    }
}
