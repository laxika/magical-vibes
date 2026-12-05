package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a player who controls the most lands, a player tied for the most included: no other player controls more
 * lands than they do (Tectonic Hellion, "each player who controls the most lands").
 *
 * @param strict whether a tie doesn't count: the player controls more lands than each other player ("if that player
 *               controls more lands than each other player", Battle Angels of Tyr; {@link #strictly()})
 */
public record PlayerControlsMostLandsPredicate(boolean strict) implements PlayerPredicate {

    public PlayerControlsMostLandsPredicate() {
        this(false);
    }

    /** A player who controls more lands than each other player. */
    public static PlayerControlsMostLandsPredicate strictly() {
        return new PlayerControlsMostLandsPredicate(true);
    }
}
