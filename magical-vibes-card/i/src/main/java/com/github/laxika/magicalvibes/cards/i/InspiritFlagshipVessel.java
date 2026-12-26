package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.ChosenPermanentPower;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneForTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "EOC", collectorNumber = "2")
public class InspiritFlagshipVessel extends Card {

    public InspiritFlagshipVessel() {
        PermanentPredicate anotherArtifact = new PermanentAllOfPredicate(List.of(
                new PermanentIsArtifactPredicate(),
                new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())));
        TargetFilter anotherArtifactTarget = new PermanentPredicateTargetFilter(
                anotherArtifact, "Target must be another artifact");

        target(anotherArtifactTarget, 0, 1)
                .addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                        TriggerOptions.DEFAULT.withEventCondition(
                                Conditions.countersOnSourceAtLeast(1, CounterType.CHARGE)),
                        new ChooseOneForTargetPermanentEffect(List.of(
                                new ChooseOneEffect.ChooseOneOption(
                                        "Put a +1/+1 counter on it",
                                        new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE),
                                        anotherArtifactTarget),
                                new ChooseOneEffect.ChooseOneOption(
                                        "Put two charge counters on it",
                                        new PutCountersEffect(CounterType.CHARGE, 2),
                                        anotherArtifactTarget)
                        )));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true, true)
                                .withDescription("creature").asStation(),
                        PutCountersEffect.onSelf(CounterType.CHARGE, new ChosenPermanentPower())
                ),
                "Tap another creature you control: Put charge counters equal to its power on Inspirit, Flagship Vessel.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        // One static ability with everything in its striation (CR 722.2b).
        Condition stationed = Conditions.countersOnSourceAtLeast(8, CounterType.CHARGE);
        ConditionalEffect becomesCreature = new ConditionalEffect(stationed,
                AnimatePermanentsEffect.spacecraft(5, 5, Set.of(Keyword.FLYING)));
        addStaticEffect(becomesCreature);
        addStaticEffect(new ConditionalEffect(stationed, new GrantEffectEffect(
                new GrantKeywordEffect(
                        Set.of(Keyword.HEXPROOF, Keyword.INDESTRUCTIBLE),
                        Subjects.otherPermanentsYouControl(),
                        anotherArtifact),
                Subjects.source())
                .partOfSameAbilityAs(becomesCreature)));
    }
}
