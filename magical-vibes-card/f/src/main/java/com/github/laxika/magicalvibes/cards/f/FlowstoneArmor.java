package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MayNotUntapDuringUntapStepEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "NEM", collectorNumber = "131")
public class FlowstoneArmor extends Card {

    public FlowstoneArmor() {
        // You may choose not to untap this artifact during your untap step.
        addStaticEffect(new MayNotUntapDuringUntapStepEffect());

        // {3}, {T}: Target creature gets +1/-1 for as long as this artifact remains tapped.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}",
                List.of(BoostEffect.target(1, -1, Duration.WHILE_SOURCE_REMAINS_TAPPED)),
                "{3}, {T}: Target creature gets +1/-1 for as long as this artifact remains tapped.",
                TargetFilters.creature()
        ));
    }
}
