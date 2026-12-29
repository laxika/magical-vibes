package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;

import java.util.List;

@CardRegistration(set = "DTK", collectorNumber = "146")
public class LightningBerserker extends Card {

    public LightningBerserker() {
        addCastingOption(new AlternateHandCast("{R}"));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{R}",
                List.of(BoostEffect.self(1, 0)),
                "{R}: Lightning Berserker gets +1/+0 until end of turn."
        ));
    }
}
