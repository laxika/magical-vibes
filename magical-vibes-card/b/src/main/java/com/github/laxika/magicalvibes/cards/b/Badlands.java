package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "SUM", collectorNumber = "282")
@CardRegistration(set = "LEA", collectorNumber = "277")
@CardRegistration(set = "3ED", collectorNumber = "282")
@CardRegistration(set = "2ED", collectorNumber = "278")
@CardRegistration(set = "ME2", collectorNumber = "225")
@CardRegistration(set = "VMA", collectorNumber = "291")
@CardRegistration(set = "ME4", collectorNumber = "241")
@CardRegistration(set = "LEB", collectorNumber = "278")
public class Badlands extends Card {

    public Badlands() {
        // {T}: Add {B} or {R} comes from its basic land types (CR 305.6).
    }
}
