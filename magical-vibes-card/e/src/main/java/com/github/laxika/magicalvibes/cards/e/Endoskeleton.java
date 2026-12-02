package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MayNotUntapDuringUntapStepEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "USG", collectorNumber = "294")
public class Endoskeleton extends Card {

    public Endoskeleton() {
        addStaticEffect(new MayNotUntapDuringUntapStepEffect());
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(BoostEffect.target(0, 3, Duration.WHILE_SOURCE_REMAINS_TAPPED)),
                "{2}, {T}: Target creature gets +0/+3 for as long as this artifact remains tapped.",
                TargetFilters.creature()
        ));
    }
}
