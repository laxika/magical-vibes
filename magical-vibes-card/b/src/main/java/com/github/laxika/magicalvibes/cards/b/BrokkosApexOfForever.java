package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardCast;

@CardRegistration(set = "IKO", collectorNumber = "179")
public class BrokkosApexOfForever extends Card {

    public BrokkosApexOfForever() {
        addCastingOption(AlternateHandCast.mutate("{2}{U/B}{G}{G}"));
        addCastingOption(GraveyardCast.mutate("{2}{U/B}{G}{G}"));
    }
}
