package com.github.laxika.magicalvibes.model;

import java.util.UUID;

/**
 * The object whose activations a restriction on an ability's use counts ("Activate only once each turn", "Activate
 * only once"): the restriction applies to that object whoever controls it (CR 602.5b), and an object that moves to
 * another zone is a new object with no memory of its earlier activations (CR 400.7).
 *
 * <p>A permanent is {@code (permanentId, BATTLEFIELD, 0)}: a permanent id already names one object, and its uses stay in
 * {@link GameData#activatedAbilityUsesThisTurn} and {@link GameData#activatedAbilityUsesThisGame}. A card in another
 * zone is {@code (cardId, zone, entry version)}, its uses in {@link GameData#zoneObjectAbilityUsesThisTurn} and
 * {@link GameData#zoneObjectAbilityUsesThisGame}; the entry version tells its stays in that zone apart. Only the
 * graveyard, exile and hand keep entry versions; a card in the stack, library or command zone is version 0, so a card
 * that left one of those zones and came back is still counted as the same object. A hand stay is told apart only when
 * the card entered the hand through {@link GameData#addCardToHand}, which every engine move uses.
 *
 * @param objectId         the permanent id, or the card id of a card in another zone
 * @param zone             the zone the object is in
 * @param zoneEntryVersion the card's stay in {@code zone}, 0 where none is kept
 */
public record ActivationUseKey(UUID objectId, Zone zone, long zoneEntryVersion) {

    /** The key of the permanent {@code permanentId}. */
    public static ActivationUseKey ofPermanent(UUID permanentId) {
        return new ActivationUseKey(permanentId, Zone.BATTLEFIELD, 0L);
    }

    /** The key of the card {@code cardId} in {@code zone}, in its current stay there. */
    public static ActivationUseKey ofCard(GameData gameData, UUID cardId, Zone zone) {
        long version = switch (zone) {
            case GRAVEYARD -> gameData.graveyardEntryVersion(cardId);
            case EXILE -> gameData.exileEntryVersions.getOrDefault(cardId, 0L);
            case HAND -> gameData.handEntryVersions.getOrDefault(cardId, 0L);
            default -> 0L;
        };
        return new ActivationUseKey(cardId, zone, version);
    }

    /** Whether the key names a permanent, whose uses are kept in the battlefield maps. */
    public boolean isPermanent() {
        return zone == Zone.BATTLEFIELD;
    }
}
