package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ExileControlledPermanentsInsteadOfDyingEffect;

@CardRegistration(set = "KHC", collectorNumber = "3")
public class CosmicIntervention extends Card {

    public CosmicIntervention() {
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new ExileControlledPermanentsInsteadOfDyingEffect()));
    }
}
