package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "MKM", collectorNumber = "11")
public class DefenestratedPhantom extends Card {

    public DefenestratedPhantom() {
        addMorph("{4}{W}");
    }
}
