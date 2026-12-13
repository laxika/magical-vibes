package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

/** Omit Variables, the prepared spell of Void Extrapolator (FRA 70), Paradox Shaper (FRA 143) and Theorix Metamage (FRA 156). */
public class OmitVariables extends Card {

    public OmitVariables() {
        // Mill three cards.
        addSpellEffect(new MillEffect(3, Subjects.you()));
    }
}
