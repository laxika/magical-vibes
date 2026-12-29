package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "FRF", collectorNumber = "108")
public class MarduScout extends Card {

    public MarduScout() {
        addCastingOption(new AlternateHandCast("{1}{R}"));
    }
}
