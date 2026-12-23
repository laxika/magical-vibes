package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "SUM", collectorNumber = "287")
@CardRegistration(set = "3ED", collectorNumber = "287")
@CardRegistration(set = "ME2", collectorNumber = "238")
@CardRegistration(set = "VMA", collectorNumber = "317")
@CardRegistration(set = "ME4", collectorNumber = "253")
@CardRegistration(set = "2ED", collectorNumber = "283")
@CardRegistration(set = "LEA", collectorNumber = "282")
@CardRegistration(set = "LEB", collectorNumber = "283")
public class Taiga extends Card {

    public Taiga() {
        // {T}: Add {R} or {G} comes from its basic land types (CR 305.6).
    }
}
