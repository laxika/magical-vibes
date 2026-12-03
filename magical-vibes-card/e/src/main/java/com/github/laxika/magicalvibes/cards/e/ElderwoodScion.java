package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.IncreaseOpponentCostForTargetingControlledPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ModifyCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;

@CardRegistration(set = "PC2", collectorNumber = "88")
@CardRegistration(set = "PCA", collectorNumber = "88")
@CardRegistration(set = "C18", collectorNumber = "177")
public class ElderwoodScion extends Card {

    public ElderwoodScion() {
        PermanentIsSourcePermanentPredicate sourcePredicate = new PermanentIsSourcePermanentPredicate();

        // Spells you cast that target this creature cost {2} less to cast.
        addStaticEffect(ModifyCostForTargetingEffect.spellsTargeting(
                TargetPredicates.permanents(sourcePredicate), -2, CostModificationScope.SELF));

        // Spells your opponents cast that target this creature cost {2} more to cast.
        addStaticEffect(new IncreaseOpponentCostForTargetingControlledPermanentEffect(
                sourcePredicate, 2, false));
    }
}
