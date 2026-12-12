package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.a.ArcOfFortune;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;

/**
 * Variable Chaser // Arc of Fortune (FRA 47).
 * <p>
 * Front face — 2/3 Human Wizard with flying and prowess (Scryfall-loaded keywords) and:
 * "This creature enters prepared." While prepared, a copy of its prepare spell {@link ArcOfFortune} sits in
 * exile and may be cast; casting it unprepares it.
 */
@CardRegistration(set = "FRA", collectorNumber = "47")
public class VariableChaserArcOfFortune extends Card {

    public VariableChaserArcOfFortune() {
        ArcOfFortune prepareSpell = new ArcOfFortune();
        prepareSpell.setSetCode(getSetCode());
        prepareSpell.setCollectorNumber(getCollectorNumber());
        setBackFaceCard(prepareSpell);

        // This creature enters prepared.
        addStaticEffect(new BecomePreparedEffect());
    }

    @Override
    public String getBackFaceClassName() {
        return "ArcOfFortune";
    }
}
