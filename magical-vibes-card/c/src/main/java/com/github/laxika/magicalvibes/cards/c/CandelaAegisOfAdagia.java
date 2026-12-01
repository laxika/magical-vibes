package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCardEffect;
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
import com.github.laxika.magicalvibes.model.effect.PutCardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "YEOE", collectorNumber = "1")
public class CandelaAegisOfAdagia extends Card {

    public CandelaAegisOfAdagia() {
        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentControlledBySourceControllerPredicate()
                )),
                "Target must be a creature you control"
        ), 0, 1).addTrigger(Triggers.enters(ObjectRelation.THIS),
                SequenceEffect.of(
                        ReturnToHandEffect.target(new PermanentIsCreaturePredicate()),
                        PerpetuallyBoostCardEffect.toCards(Subjects.cardsThisWay(StepKind.RETURN), 1, 1)));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true, true)
                                .withDescription("creature"),
                        PutCountersEffect.onSelf(CounterType.CHARGE, new ChosenPermanentPower())
                ),
                "Tap another untapped creature you control: Put charge counters equal to its power on Candela, Aegis of Adagia.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addStaticEffect(new ConditionalEffect(
                new SourceCounterThreshold(8, CounterType.CHARGE),
                new AnimatePermanentsEffect((DynamicAmount) null, (DynamicAmount) null,
                        List.of(), Set.of(), null, Set.of(CardType.CREATURE), Subjects.source(),
                        Duration.STATIC, null)));
        addStaticEffect(new ConditionalEffect(
                new SourceCounterThreshold(8, CounterType.CHARGE),
                new GrantKeywordEffect(Keyword.FLYING, Subjects.source())));

        // Station 8+ also grants the combat damage trigger
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                TriggerOptions.DEFAULT.withEventCondition(new SourceCounterThreshold(8, CounterType.CHARGE)),
                new PutCardToBattlefieldEffect(
                        new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.CREATURE),
                                new CardMaxManaValuePredicate(3)
                        )),
                        "creature"));
    }
}
