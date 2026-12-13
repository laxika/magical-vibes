package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.s.SoulTether;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;

/** Konstrari Improviser // Soul Tether (FRA 139). */
@CardRegistration(set = "FRA", collectorNumber = "139")
public class KonstrariImproviserSoulTether extends Card {

    public KonstrariImproviserSoulTether() {
        setBackFaceCard(new SoulTether());
        // This creature enters prepared.
        addStaticEffect(new BecomePreparedEffect());
    }

    @Override
    public String getBackFaceClassName() {
        return "SoulTether";
    }
}
