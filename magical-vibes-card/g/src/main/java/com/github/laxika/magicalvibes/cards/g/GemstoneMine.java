package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.NotCondition;

import java.util.List;

@CardRegistration(set = "WTH", collectorNumber = "164")
@CardRegistration(set = "TSB", collectorNumber = "119")
@CardRegistration(set = "DMR", collectorNumber = "247")
public class GemstoneMine extends Card {

    public GemstoneMine() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.MINING, new Fixed(3)));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new RemoveCounterFromSourceCost(1, CounterType.MINING),
                        new AwardAnyColorManaEffect(),
                        new ConditionalEffect(
                                new NotCondition(Conditions.countersOnSourceAtLeast(1, CounterType.MINING)),
                                new SacrificeSelfEffect())
                ),
                "{T}, Remove a mining counter from this land: Add one mana of any color."
        ));

    }
}
