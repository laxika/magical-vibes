package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.service.cost.ChosenCost;
import com.github.laxika.magicalvibes.service.cost.OptionCosts;

import java.util.List;

/**
 * How a cast uses the permission that lets it be cast from where its card is (CR 601.3): whether it is a free play
 * ("without paying its mana cost"), and what that permission costs. {@link CastSourceRules#check} makes it as the cast
 * begins, and the rules that made it pay and stamp what it took.
 */
interface SourceCastUse {

    /** A cast that uses no permission: a player's own from a hand or of their commander, for its costs. */
    SourceCastUse NO_PERMISSION = () -> false;

    boolean freePlay();

    /** What its permission costs besides mana with the objects that pay it, for {@link OptionCosts}. */
    default List<ChosenCost> costs() {
        return List.of();
    }

    /** The mana cost the cast pays in place of the spell's: {0} for a free play, else none. */
    default String replacementManaCost() {
        return freePlay() ? "{0}" : null;
    }

    /** Whether the cast owes the costs beyond its mana its permission lists ({@link CastCosts#permissionCosts}). */
    default boolean owesPermissionCosts() {
        return !costs().isEmpty();
    }

    /** Whether its permission's costs include X (CR 107.3b): X sacrifices, discards, exiles or counters. */
    default boolean costsIncludeX() {
        return false;
    }

    /** The mana it pays for {@code cost}, a cost of its permission or of the card where it is cast from. */
    default String alternativeManaCost(HandAlternativeCost cost) {
        return cost.exileManaCost();
    }
}
