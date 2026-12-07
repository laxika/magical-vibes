package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.MayNotUntapDuringUntapStepEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "DRK", collectorNumber = "16")
@CardRegistration(set = "ME1", collectorNumber = "24")
public class Preacher extends Card {

    public Preacher() {
        addStaticEffect(new MayNotUntapDuringUntapStepEffect());

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new GainControlOfTargetEffect(Duration.WHILE_SOURCE_REMAINS_TAPPED)),
                "{T}: For as long as this creature remains tapped, gain control of target creature "
                        + "of an opponent's choice they control.",
                TargetFilters.creatureAnOpponentControls()
        ).withOpponentChosenTargetByController(0, TargetFilters.creatureAnOpponentControls()));
    }
}
