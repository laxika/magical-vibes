package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;

import java.util.List;

@CardRegistration(set = "SUM", collectorNumber = "173")
@CardRegistration(set = "3ED", collectorNumber = "173")
@CardRegistration(set = "ME4", collectorNumber = "133")
@CardRegistration(set = "2ED", collectorNumber = "172")
@CardRegistration(set = "LEA", collectorNumber = "171")
@CardRegistration(set = "LEB", collectorNumber = "172")
public class RockHydra extends Card {

    public RockHydra() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new XValue()));
        addStaticEffect(PreventDamageEffect.to(Subjects.source())
                .preventing(new PreventedAmount.OfTheWhole(new CountersOnSource(CounterType.PLUS_ONE_PLUS_ONE)))
                .andThen(PreventionRider.of(RemoveCountersEffect.fromSelf(CounterType.PLUS_ONE_PLUS_ONE, new EventValue()))
                        .countingUnpreventable()));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{R}",
                List.of(PreventDamageEffect.to(Subjects.source()).preventingNext(1)),
                "{R}: Prevent the next 1 damage that would be dealt to this creature this turn."
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{R}{R}{R}",
                List.of(PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)),
                "{R}{R}{R}: Put a +1/+1 counter on this creature. Activate only during your upkeep.",
                ActivationTimingRestriction.ONLY_DURING_YOUR_UPKEEP
        ));
    }
}
