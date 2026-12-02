package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "SOK", collectorNumber = "163")
@CardRegistration(set = "SLD", collectorNumber = "2265")
public class MirenTheMoaningWell extends Card {

    public MirenTheMoaningWell() {
        // {T}: Add {C}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));

        // {3}, {T}, Sacrifice a creature: You gain life equal to the sacrificed creature's toughness.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}",
                List.of(
                        SacrificePermanentCost.creature().trackingToughness(),
                        new GainLifeEffect(new XValue())
                ),
                "{3}, {T}, Sacrifice a creature: You gain life equal to the sacrificed creature's toughness."
        ));
    }
}
