package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.ChosenPermanentPower;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.condition.SourceCounterThreshold;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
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
                new SourceCounterThreshold(2, CounterType.CHARGE),
                new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl())));
        addStaticEffect(new ConditionalEffect(
                new SourceCounterThreshold(12, CounterType.CHARGE),
                new AnimatePermanentsEffect((DynamicAmount) null, (DynamicAmount) null, List.of(), Set.of(), null,
                        Set.of(CardType.CREATURE), Subjects.source(), Duration.STATIC, null)));
        addStaticEffect(new ConditionalEffect(
                new SourceCounterThreshold(12, CounterType.CHARGE),
                new SetBasePowerToughnessEffect(3, 5, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                new SourceCounterThreshold(12, CounterType.CHARGE),
                new GrantKeywordEffect(Set.of(Keyword.FLYING, Keyword.LIFELINK), Subjects.source())));
    }
}
