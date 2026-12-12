package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

/** Seed Suture, the prepare spell of Blossom-Blessed Angel (FRA 3) and Emergency Phytomedic (FRA 130). */
public class SeedSuture extends Card {

    public SeedSuture() {
        target(TargetFilters.creature())
                .addSpellEffect(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 1));
        addSpellEffect(new GainLifeEffect(1));
    }
}
