package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.StepKind;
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
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "EOE", collectorNumber = "99")
public class EntropicBattlecruiser extends Card {

    public EntropicBattlecruiser() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true, true)
                                .withDescription("creature"),
                        PutCountersEffect.onSelf(CounterType.CHARGE, new ChosenPermanentPower())
                ),
                "Tap another untapped creature you control: Put charge counters equal to its power "
                        + "on Entropic Battlecruiser.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addTrigger(Triggers.opponentDiscardsCard(), TriggerOptions.DEFAULT.withEventCondition(
                new SourceCounterThreshold(1, CounterType.CHARGE)),
                new LoseLifeEffect(3, Subjects.triggeringPlayer()));

        addStaticEffect(new ConditionalEffect(
                new SourceCounterThreshold(8, CounterType.CHARGE),
                new AnimatePermanentsEffect(
                        (DynamicAmount) null, (DynamicAmount) null, List.of(), Set.of(), null,
                        Set.of(CardType.CREATURE), Subjects.source(), Duration.STATIC, null
                )));
        addStaticEffect(new ConditionalEffect(
                new SourceCounterThreshold(8, CounterType.CHARGE),
                new GrantKeywordEffect(Set.of(Keyword.FLYING, Keyword.DEATHTOUCH), Subjects.source())));

        addTrigger(Triggers.attacks(), TriggerOptions.DEFAULT.withEventCondition(
                new SourceCounterThreshold(8, CounterType.CHARGE)),
                new DiscardEffect(1, Subjects.eachOpponent()),
                new LoseLifeEffect(3, Subjects.except(Subjects.eachOpponent(), Subjects.playersThisWay(StepKind.DISCARD))));
    }
}
