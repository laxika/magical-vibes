package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.Zone;

import java.util.Objects;
import java.util.UUID;

/**
 * One way a player could cast a card or play a land right now, as {@link CastLegality#legalCasts} lists it: the card,
 * where it is, which of its faces is cast, the route that pays for it and whether it is played as a land. It holds no
 * live {@code Card} and nothing mutable, so it is safe to keep past the state it was read from and to hand to AI
 * planning.
 *
 * <p>A card a player could cast more than one way is listed once per face and route. The zones listed are a hand (the
 * caster's own, or another player's under Sen Triplets), the command zone, the caster's graveyard, exile, the cards
 * outside the game the caster may play and the top of each library a permission opens to the caster.
 *
 * @param zone        the zone the card is in
 * @param zoneOwnerId the player whose zone that is
 * @param cardId      the card's id
 * @param index       the card's index in that zone, as a play request names it; -1 for a card a request names by its
 *                    id (in exile or outside the game); 0 for the top card of a library, which a request names by
 *                    the library's owner
 * @param face        the face, Adventure or Omen cast, or the face played as a land
 * @param route       what lets the card be cast from its zone and pays for it
 * @param landPlay    whether the face is played as a land rather than cast
 */
public record CastOption(Zone zone, UUID zoneOwnerId, UUID cardId, int index, Face face, Route route,
                         boolean landPlay) {

    public CastOption {
        Objects.requireNonNull(zone, "zone");
        Objects.requireNonNull(zoneOwnerId, "zoneOwnerId");
        Objects.requireNonNull(cardId, "cardId");
        Objects.requireNonNull(face, "face");
        Objects.requireNonNull(route, "route");
    }

    /**
     * What lets a card be cast from its zone and pays for it, as the cast announces it (CR 601.2b): the zone's own way,
     * for which the cast chooses among the costs it may pay, one of the permissions a card in a graveyard is cast
     * through, each with its own cost (CR 118.9a), or the permissions that let a card in exile or outside the game be
     * cast or played from there, which the cast finds itself.
     */
    public sealed interface Route {

        /** The zone's own way: a card cast from a hand or the command zone, or a land played. */
        Route ZONE_CAST = new ZoneCast();

        /**
         * A card cast from exile, outside the game or the top of a library, or a land played from there, through its
         * permissions.
         */
        Route SOURCE_PERMISSION = new SourcePermission();

        /** A card cast from a hand or the command zone, or a land played: the cast chooses any cost it may pay. */
        record ZoneCast() implements Route {
        }

        /**
         * A card cast or a land played from exile, outside the game or the top of a library through the permissions
         * that let it be: a play or cast permission, its own exile cast, flashforward or foretell, a permission to play
         * it from outside the game, or one to play lands or cast spells from the top of a library (CR 601.3). The cast
         * doesn't name the permission; it finds the one that applies and pays the cost that permission forces, or the
         * spell's own (a free play, life, waterbend, a foretell or flashforward cost).
         */
        record SourcePermission() implements Route {
        }

        /**
         * A card cast from a graveyard through the permission named {@code permissionId}
         * ({@link com.github.laxika.magicalvibes.model.GraveyardCastPermission#id}), which a cast request names.
         */
        record GraveyardPermission(String permissionId) implements Route {

            public GraveyardPermission {
                Objects.requireNonNull(permissionId, "permissionId");
            }
        }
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
        SECOND_ADVENTURE,
        /**
         * The card cast face down for {3} through its morph or disguise, with only the characteristics a face-down
         * spell has (CR 702.37c, 708.2).
         */
        FACE_DOWN,
        /** A card with prototype, cast with its prototype characteristics (CR 719.3a). */
        PROTOTYPED
    }
}
