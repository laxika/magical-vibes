package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.s.SeedSuture;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;

/** Emergency Phytomedic // Seed Suture (FRA 130). */
@CardRegistration(set = "FRA", collectorNumber = "130")
public class EmergencyPhytomedicSeedSuture extends Card {

    public EmergencyPhytomedicSeedSuture() {
        setBackFaceCard(new SeedSuture());
        addStaticEffect(new BecomePreparedEffect());
    }

    @Override
    public String getBackFaceClassName() {
        return "SeedSuture";
    }
}
