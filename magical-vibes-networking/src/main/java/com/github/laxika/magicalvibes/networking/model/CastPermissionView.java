package com.github.laxika.magicalvibes.networking.model;

/**
 * One way a card in its viewer's graveyard, or on top of a library, can be cast, as the client offers it: the player picks one and the cast
 * request names it by {@code id} ({@code BeginCastRequest.castPermissionId}, CR 601.2b, 118.9a).
 *
 * @param id       the identity the cast request names
 * @param label    a short name for this way of casting ("Flashback", "Emblem", …); for a permission to cast from the top of a
 *                 library, the name of what grants it
 * @param manaCost the mana cost this way pays before cost changes, or {@code null} when it pays none or decides it as
 *                 the cast is made
 * @param paysManaCost whether this way has the card's mana cost paid, so that the cast may name one of the card's
 *                     alternative costs instead ({@link CardView#alternativeCosts}, CR 118.9a)
 * @param faceDown whether this way casts the card face down for {@code manaCost}, sent with {@code morph} (CR 702.37c)
 */
public record CastPermissionView(String id, String label, String manaCost, boolean paysManaCost, boolean faceDown) {

    public CastPermissionView(String id, String label, String manaCost, boolean paysManaCost) {
        this(id, label, manaCost, paysManaCost, false);
    }
}
