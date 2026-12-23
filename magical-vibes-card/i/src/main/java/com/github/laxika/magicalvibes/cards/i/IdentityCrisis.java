package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPlayerHandEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;

@CardRegistration(set = "ARB", collectorNumber = "81")
public class IdentityCrisis extends Card {

    public IdentityCrisis() {
        // Exile all cards from target player's hand and graveyard.
        // Both effects share the single player target (see EffectResolution.computeAllowedTargets).
        addSimultaneousSpellEffects(new ExileTargetPlayerHandEffect(),
                new ExileCardsEffect(GraveyardExileScope.TARGET_PLAYER_ENTIRE));
    }
}
