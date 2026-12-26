package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.ChosenPermanentPower;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "EOE", collectorNumber = "219")
public class InfiniteGuidelineStation extends Card {

    public InfiniteGuidelineStation() {
        PermanentCount multicoloredPermanents = new PermanentCount(
                new PermanentIsMulticoloredPredicate(), CountScope.CONTROLLER);

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new CreateTokenEffect(multicoloredPermanents, "Robot", 2, 2, null,
                        List.of(CardSubtype.ROBOT), Set.of(), Set.of(CardType.ARTIFACT)).withTapped(true));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true, true)
                                .withDescription("creature"),
                        PutCountersEffect.onSelf(CounterType.CHARGE, new ChosenPermanentPower())
                ),
                "Tap another creature you control: Put charge counters equal to its power on Infinite Guideline Station.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        // One static ability with everything in its striation (CR 722.2b).
        Condition stationed = Conditions.countersOnSourceAtLeast(12, CounterType.CHARGE);
        ConditionalEffect becomesCreature = new ConditionalEffect(stationed,
                AnimatePermanentsEffect.spacecraft(7, 15, Set.of(Keyword.FLYING)));
        addStaticEffect(becomesCreature);
        addStaticEffect(new ConditionalEffect(stationed, new GrantTriggeredAbilityEffect(
                new TriggeredAbility(Triggers.attacks(), new DrawCardEffect(multicoloredPermanents)),
                Subjects.source())
                .partOfSameAbilityAs(becomesCreature)));
    }
}
