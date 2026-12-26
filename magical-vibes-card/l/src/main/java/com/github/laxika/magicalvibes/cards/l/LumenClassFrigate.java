package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.ChosenPermanentPower;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "EOE", collectorNumber = "25")
public class LumenClassFrigate extends Card {

    public LumenClassFrigate() {
        addActivatedAbility(new ActivatedAbility(
                false, null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true, true)
                                .withDescription("creature"),
                        PutCountersEffect.onSelf(CounterType.CHARGE, new ChosenPermanentPower())),
                "Tap another untapped creature you control: Put charge counters equal to its power "
                        + "on Lumen-Class Frigate.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));
        addStaticEffect(new ConditionalEffect(
                Conditions.countersOnSourceAtLeast(2, CounterType.CHARGE),
                new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl())));
        addStaticEffect(new ConditionalEffect(Conditions.countersOnSourceAtLeast(12, CounterType.CHARGE),
                AnimatePermanentsEffect.spacecraft(3, 5, Set.of(Keyword.FLYING, Keyword.LIFELINK))));
    }
}
