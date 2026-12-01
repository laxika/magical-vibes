package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.ChosenPermanentPower;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.condition.SourceCounterThreshold;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "YEOE", collectorNumber = "2")
public class SquadronCarrier extends Card {

    public SquadronCarrier() {
        ActivatedAbility conjurePilot = new ActivatedAbility(
                false,
                "{W}",
                List.of(ConjureCardsEffect.named("EOE", "38", ConjureDestination.ontoBattlefield())),
                "Exhaust — {W}: Conjure a card named Starfighter Pilot onto the battlefield. "
                        + "(Activate each exhaust ability only once.)"
        ).withMaxActivationsPerGame(1).withExhaust();
        addActivatedAbility(conjurePilot);

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true, true)
                                .withDescription("creature").asStation(),
                        PutCountersEffect.onSelf(CounterType.CHARGE, new ChosenPermanentPower())
                ),
                "Station — Tap another creature you control: Put charge counters equal to its power "
                        + "on this Spacecraft.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addStaticEffect(new GrantActivatedAbilityEffect(
                conjurePilot,
                Subjects.permanentsYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.SPACECRAFT)));

        addStaticEffect(new ConditionalEffect(
                new SourceCounterThreshold(10, CounterType.CHARGE),
                new AnimatePermanentsEffect(
                        (DynamicAmount) null, (DynamicAmount) null, List.of(), Set.of(), null,
                        Set.of(CardType.CREATURE), Subjects.source(), Duration.STATIC, null
                )));
        addStaticEffect(new ConditionalEffect(
                new SourceCounterThreshold(10, CounterType.CHARGE),
                new GrantKeywordEffect(Keyword.FLYING, Subjects.creaturesYouControl())));
    }
}
