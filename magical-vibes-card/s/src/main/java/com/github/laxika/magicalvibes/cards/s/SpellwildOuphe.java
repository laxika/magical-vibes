package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.ModifyCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;

@CardRegistration(set = "FUT", collectorNumber = "151")
public class SpellwildOuphe extends Card {

    public SpellwildOuphe() {
        addStaticEffect(ModifyCostForTargetingEffect.spellsTargeting(
                TargetPredicates.permanents(new PermanentIsSourcePermanentPredicate()), -2,
                CostModificationScope.ALL));
    }
}
