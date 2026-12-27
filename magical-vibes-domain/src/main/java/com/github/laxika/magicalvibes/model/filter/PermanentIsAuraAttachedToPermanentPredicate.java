package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches an Aura permanent that is currently attached to a permanent, not to a player ("target Aura attached to a
 * permanent": Aura Graft, Simic Guildmage). Requires game data to evaluate because the permanent it is attached to
 * must be looked up.
 */
public record PermanentIsAuraAttachedToPermanentPredicate() implements PermanentStatePredicate {
}
