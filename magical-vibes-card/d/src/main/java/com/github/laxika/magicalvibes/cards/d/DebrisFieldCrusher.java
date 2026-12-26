package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.ChosenPermanentPower;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "EOE", collectorNumber = "131")
public class DebrisFieldCrusher extends Card {

    public DebrisFieldCrusher() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), DealDamageEffect.toAnyTarget(3));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true, true)
                                .withDescription("creature"),
                        PutCountersEffect.onSelf(CounterType.CHARGE, new ChosenPermanentPower())
                ),
                "Tap another creature you control: Put charge counters equal to its power on Debris Field Crusher.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        // One static ability with everything in its striation (CR 722.2b).
        Condition stationed = Conditions.countersOnSourceAtLeast(8, CounterType.CHARGE);
        ConditionalEffect becomesCreature = new ConditionalEffect(stationed,
                AnimatePermanentsEffect.spacecraft(1, 5, Set.of(Keyword.FLYING)));
        addStaticEffect(becomesCreature);
        addStaticEffect(new ConditionalEffect(stationed, new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        false,
                        "{1}{R}",
                        List.of(BoostEffect.self(2, 0)),
                        "{1}{R}: This Spacecraft gets +2/+0 until end of turn."),
                Subjects.source())
                .partOfSameAbilityAs(becomesCreature)));
    }
}
