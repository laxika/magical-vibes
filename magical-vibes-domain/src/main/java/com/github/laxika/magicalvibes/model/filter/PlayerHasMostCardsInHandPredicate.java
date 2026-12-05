package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a player with the most cards in hand or tied for it: no other player has more ("the player who has the most
 * cards in hand gains control of this creature" after "if a player has more cards in hand than each other player",
 * Sokenzan Renegade). Used with {@code Subjects.matching(eachPlayer(), ...)}; hand sizes are read as the effect applies.
 *
 * @param strict whether a tie doesn't count: the player has more cards in hand than each other player ("if that
 *               player has more cards in hand than each other player", Battle Angels of Tyr; {@link #strictly()})
 */
public record PlayerHasMostCardsInHandPredicate(boolean strict) implements PlayerPredicate {

    public PlayerHasMostCardsInHandPredicate() {
        this(false);
    }

    /** A player who has more cards in hand than each other player. */
    public static PlayerHasMostCardsInHandPredicate strictly() {
        return new PlayerHasMostCardsInHandPredicate(true);
    }
}
