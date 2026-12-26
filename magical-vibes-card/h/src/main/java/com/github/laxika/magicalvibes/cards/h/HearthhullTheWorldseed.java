package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.ChosenPermanentPower;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PlayAdditionalLandsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "EOC", collectorNumber = "1")
public class HearthhullTheWorldseed extends Card {

    public HearthhullTheWorldseed() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true, true)
                                .withDescription("creature"),
                        PutCountersEffect.onSelf(CounterType.CHARGE, new ChosenPermanentPower())
                ),
                "Tap another creature you control: Put charge counters equal to its power on Hearthhull, "
                        + "the Worldseed.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(
                        new SacrificePermanentCost(new PermanentIsLandPredicate(), "Sacrifice a land", false),
                        new DrawCardEffect(2),
                        new PlayAdditionalLandsEffect(1)
                ),
                "{1}, {T}, Sacrifice a land: Draw two cards. You may play an additional land this turn."
        ).withRequiredSourceCounters(CounterType.CHARGE, 2));

        // One static ability with everything in its striation (CR 722.2b).
        Condition stationed = Conditions.countersOnSourceAtLeast(8, CounterType.CHARGE);
        ConditionalEffect becomesCreature = new ConditionalEffect(stationed,
                AnimatePermanentsEffect.spacecraft(6, 7, Set.of(Keyword.FLYING, Keyword.VIGILANCE, Keyword.HASTE)));
        addStaticEffect(becomesCreature);
        addStaticEffect(new ConditionalEffect(stationed, new GrantTriggeredAbilityEffect(
                new TriggeredAbility(Triggers.sacrificed(new PermanentIsLandPredicate(), ObjectRelation.YOU_CONTROL),
                        new LoseLifeEffect(2, Subjects.eachOpponent())),
                Subjects.source())
                .partOfSameAbilityAs(becomesCreature)));
    }
}
