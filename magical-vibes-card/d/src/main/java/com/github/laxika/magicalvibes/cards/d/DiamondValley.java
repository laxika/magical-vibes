package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "ME1", collectorNumber = "175")
@CardRegistration(set = "ARN", collectorNumber = "73")
public class DiamondValley extends Card {

    public DiamondValley() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        SacrificePermanentCost.creature().trackingToughness(),
                        new GainLifeEffect(new XValue())
                ),
                "{T}, Sacrifice a creature: You gain life equal to the sacrificed creature's toughness."
        ));
    }
}
