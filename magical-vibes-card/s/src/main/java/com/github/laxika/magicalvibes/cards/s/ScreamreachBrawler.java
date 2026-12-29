package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "DTK", collectorNumber = "155")
public class ScreamreachBrawler extends Card {

    public ScreamreachBrawler() {
        addCastingOption(new AlternateHandCast("{1}{R}"));
    }
}
