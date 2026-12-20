package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.Zone;

import java.util.Objects;
import java.util.UUID;

/**
 * One way a player could cast a card or play a land right now, as {@link CastLegality#legalCasts} lists it: the card,
 * where it is, which of its faces is cast and whether it is played as a land. It holds no live {@code Card} and nothing
 * mutable, so it is safe to keep past the state it was read from and to hand to AI planning.
 *
 * <p>A card a player could cast more than one way is listed once per face. The zones listed so far are a hand (the
 * caster's own, or another player's under Sen Triplets) and the command zone; casts from a graveyard, exile and the top
 * of a library join them as their availability moves here, each naming the permission or route it uses.
 *
 * @param zone        the zone the card is in
 * @param zoneOwnerId the player whose zone that is
 * @param cardId      the card's id
 * @param index       the card's index in that zone, as a play request names it
 * @param face        the face, Adventure or Omen cast, or the face played as a land
 * @param landPlay    whether the face is played as a land rather than cast
 */
public record CastOption(Zone zone, UUID zoneOwnerId, UUID cardId, int index, Face face, boolean landPlay) {

    public CastOption {
        Objects.requireNonNull(zone, "zone");
        Objects.requireNonNull(zoneOwnerId, "zoneOwnerId");
        Objects.requireNonNull(cardId, "cardId");
        Objects.requireNonNull(face, "face");
    }

    /** Which characteristics of a card a cast uses (CR 709.3a, 712.8c, 716.3a). */
    public enum Face {
        /** The card's front face, a split card as a whole, or the characteristics a static effect has it cast with. */
        FRONT,
        /** A modal double-faced card's back face (CR 712.8c). */
        BACK,
        /** The Adventure of an adventurer card (CR 716.3a). */
        ADVENTURE,
        /** The Omen of an omen card. */
        OMEN,
        /** The Adventure a static effect grants a card that has an Adventure of its own (Starting Town NPC; CR 716.3). */
        SECOND_ADVENTURE
    }
}
