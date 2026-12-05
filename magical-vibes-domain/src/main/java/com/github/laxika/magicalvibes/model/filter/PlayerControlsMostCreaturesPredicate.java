package com.github.laxika.magicalvibes.model.filter;

import java.util.Objects;

/**
 * Matches a player who controls the most creatures, a player tied for the most included ("each player who controls the
 * most creatures investigates", No Witnesses), or the most creatures matching {@code creatureFilter} ("the player who
 * controls the most Wizards", Thoughtbound Primoc, the same filter its intervening "if" counts).
 *
 * @param creatureFilter which permanents count, judged for the effect's source; {@code null} for every creature
 * @param strict         whether a tie doesn't count: the player controls more of them than each other player ("if you
 *                       control more creatures of that type than each other player", Peer Pressure; {@link #strictly})
 */
public record PlayerControlsMostCreaturesPredicate(PermanentPredicate creatureFilter, boolean strict)
        implements PlayerPredicate {

    public PlayerControlsMostCreaturesPredicate {
        if (strict && creatureFilter == null) {
            throw new IllegalArgumentException("The strict form counts the creatures a filter names");
        }
    }

    public PlayerControlsMostCreaturesPredicate() {
        this(null, false);
    }

    public PlayerControlsMostCreaturesPredicate(PermanentPredicate creatureFilter) {
        this(creatureFilter, false);
    }

    /** A player who controls more permanents matching {@code creatureFilter} than each other player. */
    public static PlayerControlsMostCreaturesPredicate strictly(PermanentPredicate creatureFilter) {
        return new PlayerControlsMostCreaturesPredicate(Objects.requireNonNull(creatureFilter, "creatureFilter"), true);
    }
}
