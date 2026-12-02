package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MayNotUntapDuringUntapStepEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "FEM", collectorNumber = "90")
@CardRegistration(set = "FEM", collectorNumber = "149")
public class SpiritShield extends Card {

    public SpiritShield() {
        addStaticEffect(new MayNotUntapDuringUntapStepEffect());
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(BoostEffect.target(0, 2, Duration.WHILE_SOURCE_REMAINS_TAPPED)),
                "{2}, {T}: Target creature gets +0/+2 for as long as this artifact remains tapped.",
                TargetFilters.creature()
        ));
    }
}
