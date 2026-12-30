package com.github.laxika.magicalvibes.model;

import java.util.Objects;
import java.util.UUID;

/**
 * The card of a cast in progress that left its zone as the cast began (CR 601.2a), and where it was: a cast that stops
 * or fails puts it back there (CR 734.1). Nothing reports that it left or came back, as for the game it leaves only
 * once the cast is complete.
 *
 * @param zone        the zone it left: a hand, a library, a graveyard or exile
 * @param card        the card
 * @param ownerId     the player whose zone that is
 * @param index       the position it had there
 * @param exiledEntry the entry it left {@link GameData#exiledCards} with, everything it had in exile included, or
 *                    {@code null} for a card from another zone
 */
public record CardBeingCast(Zone zone, Card card, UUID ownerId, int index, ExiledCardEntry exiledEntry) {

    public CardBeingCast {
        Objects.requireNonNull(zone, "zone");
        Objects.requireNonNull(card, "card");
    }

    /** Whether it is the card {@code cardId}, taken from {@code fromZone}. */
    public boolean is(Zone fromZone, UUID cardId) {
        return zone == fromZone && card.getId().equals(cardId);
    }
}
