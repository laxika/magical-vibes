package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "8ED", collectorNumber = "179")
@CardRegistration(set = "7ED", collectorNumber = "176")
@CardRegistration(set = "UDS", collectorNumber = "77")
public class BloodshotCyclops extends Card {

    public BloodshotCyclops() {
        // {T}, Sacrifice a creature: Bloodshot Cyclops deals damage equal to the sacrificed
        // creature's power to any target. The sacrifice cost snapshots the sacrificed creature's
        // power into the entry's xValue.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        SacrificePermanentCost.creature().trackingPower(),
                        DealDamageEffect.toAnyTarget(new XValue())
                ),
                "{T}, Sacrifice a creature: Bloodshot Cyclops deals damage equal to the "
                        + "sacrificed creature's power to any target."
        ));
    }
}
