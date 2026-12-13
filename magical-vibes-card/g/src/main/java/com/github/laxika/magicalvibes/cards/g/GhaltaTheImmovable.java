package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.GreatestToughnessAmongControlled;
import com.github.laxika.magicalvibes.model.effect.AssignCombatDamageWithToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.MatchingCreaturesCanAttackAsThoughNoDefenderEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessGreaterThanPowerPredicate;

@CardRegistration(set = "FRA", collectorNumber = "197")
public class GhaltaTheImmovable extends Card {

    public GhaltaTheImmovable() {
        // This spell costs {X} less to cast, where X is the greatest toughness among creatures you control.
        addStaticEffect(new ReduceOwnCastCostEffect(new GreatestToughnessAmongControlled()));
        // Creatures you control can attack as though they didn't have defender.
        addStaticEffect(new MatchingCreaturesCanAttackAsThoughNoDefenderEffect(
                new PermanentControlledBySourceControllerPredicate()));
        // Each creature you control with toughness greater than its power assigns combat damage
        // equal to its toughness rather than its power.
        addStaticEffect(new AssignCombatDamageWithToughnessEffect(
                Subjects.creaturesYouControl(), new PermanentToughnessGreaterThanPowerPredicate()));
    }
}
