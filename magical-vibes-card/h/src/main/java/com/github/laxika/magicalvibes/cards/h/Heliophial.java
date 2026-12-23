package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.amount.ColorsSpentToCast;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;

import java.util.List;

@CardRegistration(set = "5DN", collectorNumber = "130")
public class Heliophial extends Card {

    public Heliophial() {
        addStaticEffect(new EnterWithCountersEffect(
                        CounterType.CHARGE, new ColorsSpentToCast()));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(
                        new SacrificeSelfCost(),
                        DealDamageEffect.toAnyTarget(new CountersOnSource(CounterType.CHARGE))
                ),
                "{2}, Sacrifice this artifact: It deals damage equal to the number of charge counters on it to any target."
        ));
    }
}
