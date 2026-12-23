package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "MSH", collectorNumber = "234")
public class ThorOdinson extends Card {

    public ThorOdinson() {
        addExtraPrintedKeywordInstances(Keyword.PROWESS, 1);
    }
}
