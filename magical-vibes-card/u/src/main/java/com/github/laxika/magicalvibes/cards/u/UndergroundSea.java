package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "SUM", collectorNumber = "290")
@CardRegistration(set = "3ED", collectorNumber = "290")
@CardRegistration(set = "ME2", collectorNumber = "240")
@CardRegistration(set = "VMA", collectorNumber = "323")
@CardRegistration(set = "ME4", collectorNumber = "256")
@CardRegistration(set = "2ED", collectorNumber = "286")
@CardRegistration(set = "LEA", collectorNumber = "285")
@CardRegistration(set = "LEB", collectorNumber = "286")
public class UndergroundSea extends Card {

    public UndergroundSea() {
        // {T}: Add {U} or {B} comes from its basic land types (CR 305.6).
    }
}
