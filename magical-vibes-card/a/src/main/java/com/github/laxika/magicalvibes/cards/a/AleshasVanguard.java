package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "FRF", collectorNumber = "60")
public class AleshasVanguard extends Card {

    public AleshasVanguard() {
        addCastingOption(new AlternateHandCast("{2}{B}"));
    }
}
