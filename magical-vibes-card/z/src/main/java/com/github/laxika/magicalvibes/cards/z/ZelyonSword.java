package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MayNotUntapDuringUntapStepEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "FEM", collectorNumber = "91")
public class ZelyonSword extends Card {

    public ZelyonSword() {
        addStaticEffect(new MayNotUntapDuringUntapStepEffect());

        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}",
                List.of(BoostEffect.target(2, 0, Duration.WHILE_SOURCE_REMAINS_TAPPED)),
                "{3}, {T}: Target creature gets +2/+0 for as long as this artifact remains tapped.",
                TargetFilters.creature()
        ));
    }
}
