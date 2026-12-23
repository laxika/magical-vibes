package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.amount.ColorsSpentToCast;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveXCountersFromSourceCost;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "5DN", collectorNumber = "133")
public class InfusedArrows extends Card {

    public InfusedArrows() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.CHARGE, new ColorsSpentToCast()));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new RemoveXCountersFromSourceCost(CounterType.CHARGE),
                        BoostEffect.target(
                                new Scaled(new XValue(), -1),
                                new Scaled(new XValue(), -1))
                ),
                "Remove X charge counters from Infused Arrows: Target creature gets -X/-X until end of turn.",
                TargetFilters.creature()
        ));
    }
}
