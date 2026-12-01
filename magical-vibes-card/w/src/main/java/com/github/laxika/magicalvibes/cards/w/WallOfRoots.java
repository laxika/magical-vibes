package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnSourceCost;

import java.util.List;

@CardRegistration(set = "MIR", collectorNumber = "253")
@CardRegistration(set = "TSB", collectorNumber = "89")
@CardRegistration(set = "IMA", collectorNumber = "190")
@CardRegistration(set = "NCC", collectorNumber = "319")
@CardRegistration(set = "TDC", collectorNumber = "278")
@CardRegistration(set = "ARC", collectorNumber = "73")
public class WallOfRoots extends Card {

    public WallOfRoots() {
        addActivatedAbility(new ActivatedAbility(false, null,
                List.of(new PutCounterOnSourceCost(CounterType.MINUS_ZERO_MINUS_ONE), new AwardManaEffect(ManaColor.GREEN)),
                "Put a -0/-1 counter on this creature: Add {G}. Activate only once each turn.",
                1));
    }
}
