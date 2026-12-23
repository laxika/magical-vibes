package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "SUM", collectorNumber = "291")
@CardRegistration(set = "3ED", collectorNumber = "291")
@CardRegistration(set = "2ED", collectorNumber = "287")
@CardRegistration(set = "VMA", collectorNumber = "324")
@CardRegistration(set = "ME3", collectorNumber = "215")
@CardRegistration(set = "ME4", collectorNumber = "260")
@CardRegistration(set = "LEB", collectorNumber = "287")
public class VolcanicIsland extends Card {

    public VolcanicIsland() {
        // {T}: Add {U} or {R} comes from its basic land types (CR 305.6).
    }
}
