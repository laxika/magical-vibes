package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "DTK", collectorNumber = "107")
public class KolaghanSkirmisher extends Card {

    public KolaghanSkirmisher() {
        addCastingOption(new AlternateHandCast("{2}{B}"));
    }
}
