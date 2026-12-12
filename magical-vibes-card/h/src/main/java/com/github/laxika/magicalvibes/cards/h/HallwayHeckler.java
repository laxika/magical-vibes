package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.v.ViciousVerse;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

import java.util.List;

/** Hallway Heckler // Vicious Verse (FRA 85). */
@CardRegistration(set = "FRA", collectorNumber = "85")
public class HallwayHeckler extends Card {

    public HallwayHeckler() {
        setBackFaceCard(new ViciousVerse());
        addStaticEffect(new BecomePreparedEffect());

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new DiscardCardTypeCost(null, null), new DrawCardEffect()),
                "{T}, Discard a card: Draw a card."
        ));
    }

    @Override
    public String getBackFaceClassName() {
        return "ViciousVerse";
    }
}
