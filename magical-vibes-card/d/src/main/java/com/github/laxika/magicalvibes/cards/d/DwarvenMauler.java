package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilityKind;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.ModifyCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;

@CardRegistration(set = "HOB", collectorNumber = "95")
public class DwarvenMauler extends Card {

    public DwarvenMauler() {
        addStaticEffect(ModifyCostForTargetingEffect.abilitiesTargeting(
                TargetPredicates.permanents(new PermanentIsSourcePermanentPredicate()), ActivatedAbilityKind.EQUIP, -2,
                CostModificationScope.SELF));
    }
}
