package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.LandsOfSubtypeAddExtraManaEffect;

/**
 * Molten Tide — the prepare spell of Pyre Rhymer // Molten Tide (FRA 91).
 * <p>
 * Instant: Until end of turn, whenever you tap a Mountain for mana, add an additional {R}.
 * <p>
 * Not independently registered: its oracle data is registered for the class name "MoltenTide" when
 * Pyre Rhymer (FRA 91) loads (see {@code PyreRhymerMoltenTide#getBackFaceClassName}).
 */
public class MoltenTide extends Card {

    public MoltenTide() {
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                LandsOfSubtypeAddExtraManaEffect.forYou(CardSubtype.MOUNTAIN, ManaColor.RED)));
    }
}
