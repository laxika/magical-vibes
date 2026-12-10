package com.github.laxika.magicalvibes.networking.model;

/**
 * One way a card in its viewer's graveyard can be cast, as the client offers it: the player picks one and the cast
 * request names it by {@code id} ({@code PlayCardRequest.castPermissionId}, CR 601.2b, 118.9a).
 *
 * @param id       the identity the cast request names
 * @param label    a short name for this way of casting ("Flashback", "Emblem", …); it never names a card
 * @param manaCost the mana cost this way pays before cost changes, or {@code null} when it pays none or decides it as
 *                 the cast is made
 */
public record CastPermissionView(String id, String label, String manaCost) {
}
