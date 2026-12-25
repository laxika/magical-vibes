package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.effect.ExileCreaturesInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;

@CardRegistration(set = "OGW", collectorNumber = "70")
public class FlayingTendrils extends Card {

    public FlayingTendrils() {
        addSpellEffect(BoostEffect.allCreatures(-2, -2));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new ExileCreaturesInsteadOfDyingEffect()));
    }
}
