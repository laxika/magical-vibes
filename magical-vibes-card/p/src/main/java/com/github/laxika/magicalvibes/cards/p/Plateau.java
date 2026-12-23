package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "SUM", collectorNumber = "284")
@CardRegistration(set = "LEA", collectorNumber = "279")
@CardRegistration(set = "3ED", collectorNumber = "284")
@CardRegistration(set = "VMA", collectorNumber = "308")
@CardRegistration(set = "ME3", collectorNumber = "209")
@CardRegistration(set = "ME4", collectorNumber = "249")
@CardRegistration(set = "2ED", collectorNumber = "280")
@CardRegistration(set = "LEB", collectorNumber = "280")
public class Plateau extends Card {

    public Plateau() {
        // {T}: Add {R} or {W} comes from its basic land types (CR 305.6).
    }
}
