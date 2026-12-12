package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "109")
public class InspiredTethermage extends Card {

    public InspiredTethermage() {
        // Whenever you put one or more loyalty counters on a planeswalker, put a +1/+1 counter on this creature.
        addTrigger(Triggers.youPutLoyaltyCountersOnPlaneswalker(),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE));
        // {6}: Empower Jace 2.
        addActivatedAbility(new ActivatedAbility(false, "{6}", List.of(new EmpowerJaceEffect(2)),
                "{6}: Empower Jace 2."));
    }
}
