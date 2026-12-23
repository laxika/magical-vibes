package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "171")
public class GracefulTakedown extends Card {

    public GracefulTakedown() {
        DealDamageEffect otherCreatureDamage = DealDamageEffect.bite(1, 0);
        DealDamageEffect enchantedCreaturesDamage = DealDamageEffect.bite(2, 0);
        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()))),
                "Target must be a creature you don't control"))
                .bindEffect(otherCreatureDamage).bindEffect(enchantedCreaturesDamage);
        addSimultaneousSpellEffects(otherCreatureDamage, enchantedCreaturesDamage);

        target(TargetFilters.creatureYouControl(), 0, 1);
        target(new ControlledPermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsEnchantedPredicate())),
                "Target must be an enchanted creature you control"), 0, Integer.MAX_VALUE);
    }
}
