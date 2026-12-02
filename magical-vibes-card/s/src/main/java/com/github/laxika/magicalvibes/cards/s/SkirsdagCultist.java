package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "ISD", collectorNumber = "163")
@CardRegistration(set = "DDK", collectorNumber = "53")
@CardRegistration(set = "MM3", collectorNumber = "112")
@CardRegistration(set = "SIS", collectorNumber = "44")
public class SkirsdagCultist extends Card {

    public SkirsdagCultist() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{R}",
                List.of(SacrificePermanentCost.creature(), DealDamageEffect.toAnyTarget(2)),
                "{R}, {T}, Sacrifice a creature: Skirsdag Cultist deals 2 damage to any target."
        ));
    }
}
