package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a player whose speed no other player's exceeds, a player with no speed counting as 0 (CR 702.179f). Used
 * with {@code PlayerMatches}; the speeds are read as it is checked.
 *
 * @param strict whether a tie doesn't count: the player's speed is greater than each other player's speed ("if that
 *               opponent's speed is greater than each other player's speed", Spikeshell Harrier; {@link #strictly()})
 */
public record PlayerHasGreatestSpeedPredicate(boolean strict) implements PlayerPredicate {

    public PlayerHasGreatestSpeedPredicate() {
        this(false);
    }

    /** A player whose speed is greater than each other player's speed. */
    public static PlayerHasGreatestSpeedPredicate strictly() {
        return new PlayerHasGreatestSpeedPredicate(true);
    }
}
