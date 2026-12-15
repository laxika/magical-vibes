package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.FlashSurchargeCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;

@CardRegistration(set = "INV", collectorNumber = "144")
public class GhituFire extends Card {

    public GhituFire() {
        // You may cast this spell as though it had flash if you pay {2} more to cast it.
        addCastingOption(new FlashSurchargeCast(2));

        // Ghitu Fire deals X damage to any target.
        addSpellEffect(DealDamageEffect.toAnyTarget(new XValue()));
    }
}
