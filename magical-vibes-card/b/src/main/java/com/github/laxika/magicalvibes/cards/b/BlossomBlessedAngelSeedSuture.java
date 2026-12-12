package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.s.SeedSuture;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;

/** Blossom-Blessed Angel // Seed Suture (FRA 3). */
@CardRegistration(set = "FRA", collectorNumber = "3")
public class BlossomBlessedAngelSeedSuture extends Card {

    public BlossomBlessedAngelSeedSuture() {
        setBackFaceCard(new SeedSuture());
        addStaticEffect(new BecomePreparedEffect());
    }

    @Override
    public String getBackFaceClassName() {
        return "SeedSuture";
    }
}
