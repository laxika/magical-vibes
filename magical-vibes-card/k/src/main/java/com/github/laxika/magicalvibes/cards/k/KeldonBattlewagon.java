package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.ChosenPermanentPower;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "PCY", collectorNumber = "139")
public class KeldonBattlewagon extends Card {

    public KeldonBattlewagon() {
        addStaticEffect(new CantBlockEffect());
        addTrigger(Triggers.attacks(), RegisterDelayedStepTriggerEffect.aboutSourceAtNext(Triggers.endOfCombat(),
                        SacrificeSelfEffect.ofTriggeringPermanent()));
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), false, true)
                                .withDescription("creature"),
                        BoostEffect.self(new ChosenPermanentPower(), new Fixed(0))),
                "Tap an untapped creature you control: This creature gets +X/+0 until end of turn, "
                        + "where X is the power of the creature tapped this way."
        ));
    }
}
