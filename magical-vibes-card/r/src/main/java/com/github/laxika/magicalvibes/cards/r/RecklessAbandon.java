package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

@CardRegistration(set = "UDS", collectorNumber = "94")
@CardRegistration(set = "DDN", collectorNumber = "20")
public class RecklessAbandon extends Card {

    public RecklessAbandon() {
        addCastingCost(SacrificePermanentCost.creature());
        addSpellEffect(DealDamageEffect.toAnyTarget(4));
    }
}
