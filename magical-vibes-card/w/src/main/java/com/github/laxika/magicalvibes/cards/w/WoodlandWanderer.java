package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.amount.ColorsSpentToCast;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;

@CardRegistration(set = "BFZ", collectorNumber = "198")
@CardRegistration(set = "PIO", collectorNumber = "201")
public class WoodlandWanderer extends Card {

    public WoodlandWanderer() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new ColorsSpentToCast()));
    }
}
