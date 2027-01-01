package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EnergyCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "PIP", collectorNumber = "10")
@CardRegistration(set = "PIP", collectorNumber = "538")
@CardRegistration(set = "PIP", collectorNumber = "363")
@CardRegistration(set = "PIP", collectorNumber = "891")
public class AutomatedAssemblyLine extends Card {

    public AutomatedAssemblyLine() {
        addTrigger(Triggers.creaturesYouControlDealCombatDamageToPlayer()
                        .withFilter(new PermanentAllOfPredicate(List.of(
                                new PermanentIsArtifactPredicate(),
                                new PermanentIsCreaturePredicate()))),
                new EnergyCountersEffect(1));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new PayEnergyCost(3),
                        CreateTokenEffect.colorlessCreature("Robot", 3, 3, CardSubtype.ROBOT)
                                .withTypes(CardType.ARTIFACT).tapped()),
                "Pay {E}{E}{E}: Create a tapped 3/3 colorless Robot artifact creature token."
        ).withActivationCondition(Conditions.energyAtLeast(3),
                "You need at least three energy counters to activate this ability."));
    }
}
