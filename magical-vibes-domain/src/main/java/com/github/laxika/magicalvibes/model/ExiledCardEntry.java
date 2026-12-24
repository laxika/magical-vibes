package com.github.laxika.magicalvibes.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Tracks a single exiled card with its owner and the permanent or planar object that exiled it. Derive an entry from
 * another with the {@code with...} methods, never by re-listing the components in a constructor call, so a component
 * added later isn't silently dropped.
 *
 * @param card                        the exiled card
 * @param ownerId                     the player whose exile zone this card belongs to
 * @param sourcePermanentId           the permanent or planar object that caused the exile (for tracking),
 *                                    or {@code null} if not tracked with a specific source
 * @param faceDown                    whether the card is exiled face down (CR 406.3 — hideaway,
 *                                    Grimoire Thief, Necropotence, ...); hidden from opponents
 * @param exilerId                    the player who exiled it, where a reader asks ("exiled by you"); {@code null}
 *                                    when not recorded
 * @param exiledTurnNumber            the turn it was exiled on; -1 when not recorded
 * @param controllerTurnsTakenAtExile how many turns the exiling player had taken when it was exiled; -1 when not
 *                                    recorded
 * @param abilityLink                 the link of the source's ability that exiled it, which only that ability's
 *                                    linked readers read (CR 607.2a); {@code null} for an ability recording none
 * @param copyScopeId                 the copy effect that supplied the source's exiling ability
 *                                    ({@link Card#getCopyScopeId()}); {@code null} for an ability the source has as
 *                                    no copy. A linked reader reads only the cards exiled under its own scope, so
 *                                    a permanent that becomes a copy doesn't read what its earlier abilities exiled
 *                                    (CR 607.1, 707.7)
 * @param hiddenId                    the id a player who may not look at this face-down card is sent in its place,
 *                                    drawn anew each time the card is exiled or turned face down and kept while it
 *                                    stays so: the card's own id, seen while it was public, would tell that player
 *                                    which card it is (CR 400.7, 406.3). {@code null} for a face-up card
 * @param exiledWithoutLook           whether the ability that exiled it face down lets nobody look at it (CR 406.3),
 *                                    recorded as it is exiled: what its source becomes later gives no look
 * @param copyCreationZone            the zone this card copy, waiting here to be cast, was created in (CR 707.12): its
 *                                    caster's hand for God-Eternal Kefnet, a graveyard for Spellweaver Volute;
 *                                    {@code null} for a card, and for a copy of a card in another player's hand, as no
 *                                    zone value tells that hand from its caster's
 */
public record ExiledCardEntry(Card card, UUID ownerId, UUID sourcePermanentId, boolean faceDown,
                              UUID exilerId, int exiledTurnNumber,
                              int controllerTurnsTakenAtExile, String abilityLink, UUID copyScopeId,
                              UUID hiddenId, boolean exiledWithoutLook, Zone copyCreationZone) {

    public ExiledCardEntry {
        hiddenId = !faceDown ? null : hiddenId == null ? UUID.randomUUID() : hiddenId;
    }

    public ExiledCardEntry(Card card, UUID ownerId, UUID sourcePermanentId, boolean faceDown,
                           UUID exilerId, int exiledTurnNumber, int controllerTurnsTakenAtExile,
                           String abilityLink, UUID copyScopeId, UUID hiddenId) {
        this(card, ownerId, sourcePermanentId, faceDown, exilerId, exiledTurnNumber,
                controllerTurnsTakenAtExile, abilityLink, copyScopeId, hiddenId, false, null);
    }

    public ExiledCardEntry(Card card, UUID ownerId, UUID sourcePermanentId, boolean faceDown,
                           UUID exilerId, int exiledTurnNumber,
                           int controllerTurnsTakenAtExile, String abilityLink, UUID copyScopeId) {
        this(card, ownerId, sourcePermanentId, faceDown, exilerId, exiledTurnNumber,
                controllerTurnsTakenAtExile, abilityLink, copyScopeId, null);
    }

    public ExiledCardEntry(Card card, UUID ownerId, UUID sourcePermanentId, boolean faceDown,
                           UUID exilerId, int exiledTurnNumber, int controllerTurnsTakenAtExile) {
        this(card, ownerId, sourcePermanentId, faceDown, exilerId, exiledTurnNumber,
                controllerTurnsTakenAtExile, null, null);
    }

    public ExiledCardEntry(Card card, UUID ownerId, UUID sourcePermanentId) {
        this(card, ownerId, sourcePermanentId, false, null, -1, -1);
    }

    public ExiledCardEntry(Card card, UUID ownerId, UUID sourcePermanentId, boolean faceDown) {
        this(card, ownerId, sourcePermanentId, faceDown, null, -1, -1);
    }

    public ExiledCardEntry(Card card, UUID ownerId, UUID sourcePermanentId, boolean faceDown,
                           UUID exilerId) {
        this(card, ownerId, sourcePermanentId, faceDown, exilerId, -1, -1);
    }

    public ExiledCardEntry(Card card, UUID ownerId, UUID sourcePermanentId, boolean faceDown,
                           int exiledTurnNumber) {
        this(card, ownerId, sourcePermanentId, faceDown, null, exiledTurnNumber, -1);
    }

    public ExiledCardEntry(Card card, UUID ownerId, UUID sourcePermanentId, boolean faceDown,
                           UUID exilerId, int exiledTurnNumber) {
        this(card, ownerId, sourcePermanentId, faceDown, exilerId, exiledTurnNumber, -1);
    }

    /**
     * Whether {@code id} names this exiled card: its card's id, or while it is face down also its
     * {@link #hiddenId()}.
     */
    public boolean isIdentifiedBy(UUID id) {
        return id != null && (id.equals(card.getId()) || id.equals(hiddenId));
    }

    /**
     * Whether this card was exiled with the permanent {@code sourcePermanentId} by an ability of the copy effect
     * {@code copyScopeId} ({@code null} for the source's abilities as no copy): a linked reader of that permanent's
     * abilities under that copy effect counts it among the cards "exiled with" it (CR 607.1, 707.7).
     */
    public boolean exiledWithUnderScope(UUID sourcePermanentId, UUID copyScopeId) {
        return sourcePermanentId != null && sourcePermanentId.equals(this.sourcePermanentId)
                && Objects.equals(copyScopeId, this.copyScopeId);
    }

    /**
     * As {@link #exiledWithUnderScope}, for a linked reader of {@code readingCard}'s abilities: the resolving
     * ability's card, or the permanent's current card for a static or mana ability ({@code null}: no copy effect).
     */
    public boolean exiledWith(UUID sourcePermanentId, Card readingCard) {
        return exiledWithUnderScope(sourcePermanentId, readingCard == null ? null : readingCard.getCopyScopeId());
    }

    public ExiledCardEntry withAbilityLink(String link) {
        return new ExiledCardEntry(card, ownerId, sourcePermanentId, faceDown, exilerId,
                exiledTurnNumber, controllerTurnsTakenAtExile, link, copyScopeId, hiddenId, exiledWithoutLook,
                copyCreationZone);
    }

    /** This entry with the card object {@code changed} in place of its card (a perpetual change, Bombardment). */
    public ExiledCardEntry withCard(Card changed) {
        return new ExiledCardEntry(changed, ownerId, sourcePermanentId, faceDown, exilerId,
                exiledTurnNumber, controllerTurnsTakenAtExile, abilityLink, copyScopeId, hiddenId, exiledWithoutLook,
                copyCreationZone);
    }

    /** This entry in {@code newOwnerId}'s exile zone (an ante exchange). */
    public ExiledCardEntry withOwnerId(UUID newOwnerId) {
        return new ExiledCardEntry(card, newOwnerId, sourcePermanentId, faceDown, exilerId,
                exiledTurnNumber, controllerTurnsTakenAtExile, abilityLink, copyScopeId, hiddenId, exiledWithoutLook,
                copyCreationZone);
    }

    /** This entry face up or face down; a card turned face down here gets a hidden id of its own. */
    public ExiledCardEntry withFaceDown(boolean down) {
        return new ExiledCardEntry(card, ownerId, sourcePermanentId, down, exilerId,
                exiledTurnNumber, controllerTurnsTakenAtExile, abilityLink, copyScopeId,
                faceDown ? hiddenId : null, exiledWithoutLook, copyCreationZone);
    }

    /** This entry recording {@code exiler} as the player who exiled it. */
    public ExiledCardEntry withExilerId(UUID exiler) {
        return new ExiledCardEntry(card, ownerId, sourcePermanentId, faceDown, exiler,
                exiledTurnNumber, controllerTurnsTakenAtExile, abilityLink, copyScopeId, hiddenId, exiledWithoutLook,
                copyCreationZone);
    }

    /**
     * This entry exiled with {@code newSourcePermanentId} under its copy effect {@code newCopyScopeId}; both
     * {@code null} for a card no longer tracked with a source.
     */
    public ExiledCardEntry withSource(UUID newSourcePermanentId, UUID newCopyScopeId) {
        return new ExiledCardEntry(card, ownerId, newSourcePermanentId, faceDown, exilerId,
                exiledTurnNumber, controllerTurnsTakenAtExile, abilityLink, newCopyScopeId, hiddenId, exiledWithoutLook,
                copyCreationZone);
    }

    /** This entry exiled by an ability that lets nobody look at it while it stays face down. */
    public ExiledCardEntry withoutLook() {
        return new ExiledCardEntry(card, ownerId, sourcePermanentId, faceDown, exilerId,
                exiledTurnNumber, controllerTurnsTakenAtExile, abilityLink, copyScopeId, hiddenId, true,
                copyCreationZone);
    }

    /** This entry of a card copy created in {@code zone}. */
    public ExiledCardEntry withCopyCreationZone(Zone zone) {
        return new ExiledCardEntry(card, ownerId, sourcePermanentId, faceDown, exilerId,
                exiledTurnNumber, controllerTurnsTakenAtExile, abilityLink, copyScopeId, hiddenId, exiledWithoutLook,
                zone);
    }

    /** The zone a spell cast from here is cast from: exile, or the zone the card copy was created in (CR 707.12). */
    public Zone castZone() {
        return copyCreationZone == null ? Zone.EXILE : copyCreationZone;
    }
}
