package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a player with the most life or tied for most life: no other player has more life than they do ("choose a
 * player with the most life or tied for most life", The Black Gate). Used with
 * {@code Subjects.matching(eachPlayer(), ...)}; the life totals are read as the effect applies.
 *
 * @param strict whether a tie doesn't count: the player has more life than each other player ("if that player has
 *               more life than each other player", Battle Angels of Tyr; {@link #strictly()})
 */
public record PlayerHasMostLifePredicate(boolean strict) implements PlayerPredicate {

    public PlayerHasMostLifePredicate() {
        this(false);
    }

    /** A player who has more life than each other player. */
    public static PlayerHasMostLifePredicate strictly() {
        return new PlayerHasMostLifePredicate(true);
    }
}
