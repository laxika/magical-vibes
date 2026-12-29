package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;

import java.util.List;

@CardRegistration(set = "FIC", collectorNumber = "57")
@CardRegistration(set = "FIC", collectorNumber = "154")
public class SabinMasterMonk extends Card {

    public SabinMasterMonk() {
        addCastingOption(AlternateHandCast.blitz("{2}{R}{R}", List.of(new DiscardCardTypeCost(null, null))));
        addCastingOption(new GraveyardCast(null, "{2}{R}{R}",
                List.of(new DiscardCardTypeCost(null, null)), null));
    }
}
