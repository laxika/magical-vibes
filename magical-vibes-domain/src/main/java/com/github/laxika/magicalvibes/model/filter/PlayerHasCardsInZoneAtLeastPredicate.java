package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.Zone;
import java.util.Objects;

/**
 * Matches a player with at least {@code minimum} cards in their own {@code zone}: their library, graveyard or hand.
 * As the deciders of an "each player may [exile N cards from their graveyard | ante the top card of their library]"
 * offer it leaves out the players who couldn't do it, who can't choose to (CR 608.2d): Carrion Rats, Carrion Wurm,
 * Rebirth.
 *
 * @param zone    the player's own zone counted: {@link Zone#LIBRARY}, {@link Zone#GRAVEYARD} or {@link Zone#HAND}
 * @param minimum the fewest cards it must hold; at least 1
 */
public record PlayerHasCardsInZoneAtLeastPredicate(Zone zone, int minimum) implements PlayerPredicate {

    public PlayerHasCardsInZoneAtLeastPredicate {
        Objects.requireNonNull(zone, "zone");
        if (zone != Zone.LIBRARY && zone != Zone.GRAVEYARD && zone != Zone.HAND) {
            throw new IllegalArgumentException("A player's own cards are counted in a library, graveyard or hand: "
                    + zone);
        }
        if (minimum < 1) {
            throw new IllegalArgumentException("A player has at least 1 card or more: " + minimum);
        }
    }
}
