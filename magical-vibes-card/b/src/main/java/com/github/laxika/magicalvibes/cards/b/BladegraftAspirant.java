package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilityKind;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.ModifyCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForMatchingSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;

@CardRegistration(set = "ONE", collectorNumber = "122")
public class BladegraftAspirant extends Card {

    public BladegraftAspirant() {
        addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(
                new CardSubtypePredicate(CardSubtype.EQUIPMENT), 1, CostModificationScope.SELF));
        addStaticEffect(ModifyCostForTargetingEffect.abilitiesTargeting(
                        TargetPredicates.permanents(new PermanentIsSourcePermanentPredicate()),
                        ActivatedAbilityKind.ANY, -1, CostModificationScope.SELF)
                .ofAbilitySources(new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT)));
    }
}
