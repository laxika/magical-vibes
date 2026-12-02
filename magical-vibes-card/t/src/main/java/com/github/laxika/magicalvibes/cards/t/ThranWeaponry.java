package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.EchoEffect;
import com.github.laxika.magicalvibes.model.effect.MayNotUntapDuringUntapStepEffect;

import java.util.List;

@CardRegistration(set = "ULG", collectorNumber = "135")
public class ThranWeaponry extends Card {

    public ThranWeaponry() {
        addStaticEffect(new EchoEffect("{4}"));
        addStaticEffect(new MayNotUntapDuringUntapStepEffect());

        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(BoostEffect.allCreatures(2, 2, null, Duration.WHILE_SOURCE_REMAINS_TAPPED)),
                "{2}, {T}: All creatures get +2/+2 for as long as this artifact remains tapped."
        ));
    }
}
