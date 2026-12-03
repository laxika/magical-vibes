package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.ModifyCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "STX", collectorNumber = "197")
@CardRegistration(set = "SOC", collectorNumber = "317")
public class KillianInkDuelist extends Card {

    public KillianInkDuelist() {
        addStaticEffect(ModifyCostForTargetingEffect.spellsTargeting(
                TargetPredicates.permanents(new PermanentIsCreaturePredicate()), -2, CostModificationScope.SELF));
    }
}
