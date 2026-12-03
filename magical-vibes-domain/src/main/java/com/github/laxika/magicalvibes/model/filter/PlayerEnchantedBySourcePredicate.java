package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches the player the source Aura is attached to ("enchanted player", Infectious Curse). Needs the source permanent
 * to evaluate; without one it matches no player.
 */
public record PlayerEnchantedBySourcePredicate() implements PlayerPredicate {
}
