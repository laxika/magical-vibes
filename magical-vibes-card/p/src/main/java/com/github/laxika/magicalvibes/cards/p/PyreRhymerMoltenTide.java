package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.m.MoltenTide;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;

/**
 * Pyre Rhymer // Molten Tide (FRA 91).
 * <p>
 * Front face — 3/3 Elemental Sorcerer with Prowess and Prepared (auto-loaded from Scryfall keywords) and:
 * "This creature enters prepared." While prepared, a copy of its prepare spell {@link MoltenTide} sits in
 * exile and may be cast; casting it unprepares it.
 */
@CardRegistration(set = "FRA", collectorNumber = "91")
public class PyreRhymerMoltenTide extends Card {

    public PyreRhymerMoltenTide() {
        setBackFaceCard(new MoltenTide());

        // This creature enters prepared.
        addStaticEffect(new BecomePreparedEffect());
    }

    @Override
    public String getBackFaceClassName() {
        return "MoltenTide";
    }
}
