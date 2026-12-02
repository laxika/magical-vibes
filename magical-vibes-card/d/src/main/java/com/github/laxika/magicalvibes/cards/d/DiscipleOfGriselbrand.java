package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "ISD", collectorNumber = "98")
@CardRegistration(set = "C13", collectorNumber = "74")
public class DiscipleOfGriselbrand extends Card {

    public DiscipleOfGriselbrand() {
        // {1}, Sacrifice a creature: You gain life equal to the sacrificed creature's toughness.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(SacrificePermanentCost.creature().trackingToughness(), new GainLifeEffect(new XValue())),
                "{1}, Sacrifice a creature: You gain life equal to the sacrificed creature's toughness."
        ));
    }
}
