package com.github.laxika.magicalvibes.model.effect;

/**
 * An evasion restriction on how many creatures may block a creature (CR 509.1b): "can't be blocked by more than N
 * creatures" (Stalking Tiger, {@link #atMost}) or "can't be blocked except by N or more creatures" (Guile,
 * {@link #atLeast}; menace, CR 702.111b, is the keyword's own two-creature minimum and stays a keyword). Restrictions on
 * one creature are cumulative: the largest minimum and the smallest maximum apply.
 *
 * <p>Whom it restricts comes from where it sits: printed as a static ability, the creature itself; on an Aura or
 * Equipment, the creature it's attached to ("enchanted creature can't be blocked by more than one creature"); as a
 * floating or granted effect, the affected creature (Full Steam Ahead). A set of creatures is named by wrapping it in
 * {@link GrantNonAbilityEffectEffect} with a subject and filter, since the restriction is not an ability those creatures
 * have (Familiar Ground's "each creature you control", Challenger Troll's "with power 4 or greater", Sonorous
 * Howlbonder's "with menace").
 *
 * @param minBlockers the fewest creatures that may block it; 1 for no minimum
 * @param maxBlockers the most creatures that may block it; {@link Integer#MAX_VALUE} for no maximum
 */
public record BlockerCountRestrictionEffect(int minBlockers, int maxBlockers) implements CardEffect {

    public BlockerCountRestrictionEffect {
        if (minBlockers < 1 || maxBlockers < 1) {
            throw new IllegalArgumentException("Blocker bounds must be at least 1");
        }
    }

    /** "Can't be blocked by more than {@code maxBlockers} creatures." */
    public static BlockerCountRestrictionEffect atMost(int maxBlockers) {
        return new BlockerCountRestrictionEffect(1, maxBlockers);
    }

    /** "Can't be blocked except by {@code minBlockers} or more creatures." */
    public static BlockerCountRestrictionEffect atLeast(int minBlockers) {
        return new BlockerCountRestrictionEffect(minBlockers, Integer.MAX_VALUE);
    }
}
