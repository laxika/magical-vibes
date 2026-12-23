package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "SUM", collectorNumber = "288")
@CardRegistration(set = "LEA", collectorNumber = "283")
@CardRegistration(set = "3ED", collectorNumber = "288")
@CardRegistration(set = "2ED", collectorNumber = "284")
@CardRegistration(set = "VMA", collectorNumber = "321")
@CardRegistration(set = "ME3", collectorNumber = "213")
@CardRegistration(set = "ME4", collectorNumber = "254")
@CardRegistration(set = "LEB", collectorNumber = "284")
public class TropicalIsland extends Card {

    public TropicalIsland() {
        // {T}: Add {G} or {U} comes from its basic land types (CR 305.6).
    }
}
