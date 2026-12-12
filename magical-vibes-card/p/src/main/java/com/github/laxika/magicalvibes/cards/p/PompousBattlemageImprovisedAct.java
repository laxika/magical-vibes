package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.i.ImprovisedAct;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;

/**
 * Pompous Battlemage // Improvised Act (FRA 90).
 * <p>
 * Front face — 1/1 Goblin Sorcerer with Prowess and Prepared (auto-loaded from Scryfall keywords) and:
 * "This creature enters prepared." While prepared, a copy of its prepare spell {@link ImprovisedAct} sits in
 * exile and may be cast; casting it unprepares it.
 */
@CardRegistration(set = "FRA", collectorNumber = "90")
public class PompousBattlemageImprovisedAct extends Card {

    public PompousBattlemageImprovisedAct() {
        setBackFaceCard(new ImprovisedAct());

        // This creature enters prepared.
        addStaticEffect(new BecomePreparedEffect());
    }

    @Override
    public String getBackFaceClassName() {
        return "ImprovisedAct";
    }
}
