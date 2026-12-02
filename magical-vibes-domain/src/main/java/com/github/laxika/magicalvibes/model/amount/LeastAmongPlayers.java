package com.github.laxika.magicalvibes.model.amount;

import java.util.Objects;

/**
 * The smallest value {@code amount} takes for any player in the game, each player read as the player the amount
 * calls "you" ("the number of lands controlled by the player who controls the fewest" =
 * {@code LeastAmongPlayers(PermanentCount(land, CONTROLLER))}, Balance). {@link #aboveLeast} is "their number over the
 * fewest", the excess a player gives up to come down to it.
 */
public record LeastAmongPlayers(DynamicAmount amount) implements DynamicAmount {

    public LeastAmongPlayers {
        Objects.requireNonNull(amount, "amount");
    }

    /**
     * How far {@code amount}, read for "you", is above its smallest value among the players ("discards cards down to
     * the number of cards in the hand of the player who has the fewest": {@code aboveLeast(CardsInHand(CONTROLLER))}
     * read per discarding player); 0 for the player with the fewest.
     */
    public static DynamicAmount aboveLeast(DynamicAmount amount) {
        return new Sum(amount, new Scaled(new LeastAmongPlayers(amount), -1));
    }
}
