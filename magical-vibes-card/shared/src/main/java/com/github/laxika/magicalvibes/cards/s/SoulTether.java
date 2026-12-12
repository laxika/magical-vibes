package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

/** Soul Tether, the prepare spell of Heartwood Crafter // Soul Tether (FRA 105). */
public class SoulTether extends Card {

    public SoulTether() {
        // Create a Heartwood token. (It's a red and green artifact with "{T}: Add {R} or {G}.")
        addSpellEffect(CreateTokenEffect.ofHeartwoodToken(1));
    }
}
