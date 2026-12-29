package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "EOE", collectorNumber = "235")
public class BygoneColossus extends Card {

    public BygoneColossus() {
        addCastingOption(new AlternateHandCast("{3}"));
    }
}
