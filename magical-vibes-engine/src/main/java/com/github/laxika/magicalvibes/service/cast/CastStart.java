package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.networking.message.BeginCastRequest;

import java.util.Objects;
import java.util.UUID;

/**
 * What a player names as they begin casting a card or play a land, before the engine asks them each choice the cast
 * announces (CR 601.2b): the card and where it is, and the way it is cast or played, which restricts those choices.
 *
 * @param source                 the card, in the zone it is cast or played from
 * @param face                   the face cast or played, {@code null} to be asked when more than one is possible; the
 *                               permission a graveyard cast uses decides its face when none is named
 * @param alternativeCostId      which alternative cost the cast pays ({@link HandAlternativeCost#id}), {@code null} for
 *                               none (CR 118.9a); a face-down cast pays the card's own, the {3} of its morph or
 *                               disguise (CR 702.37c)
 * @param castPermissionId       which permission a cast from a graveyard or the top of a library uses, {@code null} when
 *                               the engine finds it
 * @param forcesAlternativeCost  whether the cast pays the one alternative cost the card has without naming it: the
 *                               printed one, or the flashforward cost of a card in exile
 */
public record CastStart(Source source, CastOption.Face face, String alternativeCostId, String castPermissionId,
                        boolean forcesAlternativeCost) {

    /** Where the card is, and which card of that zone it is. */
    public sealed interface Source {

        /** The card at {@code index} of {@code ownerId}'s hand, the acting player's own when {@code null}. */
        record Hand(int index, UUID ownerId) implements Source {
        }

        /** The commander {@code cardId} in the acting player's command zone (CR 903.8). */
        record Command(UUID cardId) implements Source {
        }

        /** The card at {@code index} of the acting player's graveyard, played as a {@code land} or cast. */
        record Graveyard(int index, boolean land) implements Source {
        }

        /** The card {@code cardId}, in exile or outside the game. */
        record Exile(UUID cardId) implements Source {
        }

        /** The top card of {@code ownerId}'s library, or of the first the player may cast from when {@code null}. */
        record LibraryTop(UUID ownerId) implements Source {
        }
    }

    public CastStart {
        Objects.requireNonNull(source, "source");
        if (face == CastOption.Face.FACE_DOWN) {
            if (forcesAlternativeCost
                    || alternativeCostId != null && !alternativeCostId.equals(HandAlternativeCost.PRINTED_ID)) {
                throw new IllegalArgumentException("A face-down cast pays no other alternative cost");
            }
            alternativeCostId = HandAlternativeCost.PRINTED_ID;
        }
        if (face == CastOption.Face.SECOND_ADVENTURE && !(source instanceof Source.Hand)) {
            throw new IllegalArgumentException("Only an Adventure cast from hand names a granted Adventure");
        }
        boolean graveyardLand = source instanceof Source.Graveyard graveyard && graveyard.land();
        if (graveyardLand && face != null && face != CastOption.Face.FRONT && face != CastOption.Face.BACK) {
            throw new IllegalArgumentException("Only a card's own face is played as a land");
        }
        if (graveyardLand && alternativeCostId != null) {
            throw new IllegalArgumentException("Only a cast names an alternative cost");
        }
        if (forcesAlternativeCost && (source instanceof Source.Graveyard
                || source instanceof Source.Exile && face == CastOption.Face.ADVENTURE)) {
            throw new IllegalArgumentException("This cast has to name the cost it pays");
        }
        // Any other cast would ignore it unseen.
        if (castPermissionId != null
                && (graveyardLand || !(source instanceof Source.Graveyard || source instanceof Source.LibraryTop))) {
            throw new IllegalArgumentException(
                    "Only a cast from a graveyard or the top of a library names a cast permission");
        }
    }

    private static CastStart of(Source source) {
        return new CastStart(source, null, null, null, false);
    }

    /** The card at {@code index} of the acting player's hand, nothing else named. */
    public static CastStart fromHand(int index) {
        return of(new Source.Hand(index, null));
    }

    /** The commander {@code cardId}, nothing else named. */
    public static CastStart fromCommandZone(UUID cardId) {
        return of(new Source.Command(cardId));
    }

    /** A cast of the card at {@code index} of the acting player's graveyard, nothing else named. */
    public static CastStart fromGraveyard(int index) {
        return of(new Source.Graveyard(index, false));
    }

    /** The card {@code cardId} in exile or outside the game, nothing else named. */
    public static CastStart fromExile(UUID cardId) {
        return of(new Source.Exile(cardId));
    }

    /** The top card of the first library the player may cast from, nothing else named. */
    public static CastStart fromLibraryTop() {
        return of(new Source.LibraryTop(null));
    }

    /** The way {@code option} lists, naming its face and its permission. */
    public static CastStart of(CastOption option) {
        Source source = switch (option.zone()) {
            case HAND -> new Source.Hand(option.index(), option.zoneOwnerId());
            case COMMAND -> new Source.Command(option.cardId());
            case GRAVEYARD -> new Source.Graveyard(option.index(), option.landPlay());
            case EXILE, OUTSIDE_GAME -> new Source.Exile(option.cardId());
            case LIBRARY -> new Source.LibraryTop(option.zoneOwnerId());
            default -> throw new IllegalArgumentException("No cast begins from " + option.zone());
        };
        return new CastStart(source, option.face(), null,
                option.route() instanceof CastOption.Route.GraveyardPermission permission ? permission.permissionId()
                        : null, false);
    }

    /**
     * What a client's {@code request} names.
     *
     * @throws IllegalArgumentException when it names two zones or two faces, or a way its zone doesn't have
     */
    public static CastStart of(BeginCastRequest request) {
        boolean adventure = Boolean.TRUE.equals(request.adventure());
        boolean grantedAdventure = Boolean.TRUE.equals(request.grantedAdventure());
        if (grantedAdventure && !adventure) {
            throw new IllegalArgumentException("Only an Adventure cast from hand names a granted Adventure");
        }
        boolean faceDown = Boolean.TRUE.equals(request.faceDown());
        if ((adventure || faceDown) && Boolean.TRUE.equals(request.prototyped())) {
            throw new IllegalArgumentException("A prototyped cast has only its prototype characteristics");
        }
        if (faceDown && adventure) {
            throw new IllegalArgumentException("A face-down spell can't be cast as an Adventure");
        }
        CastOption.Face face = faceDown ? CastOption.Face.FACE_DOWN
                : grantedAdventure ? CastOption.Face.SECOND_ADVENTURE
                : adventure ? CastOption.Face.ADVENTURE
                : request.prototyped() == null ? null
                : request.prototyped() ? CastOption.Face.PROTOTYPED : CastOption.Face.FRONT;
        return new CastStart(sourceOf(request), face, request.alternativeCostId(), request.castPermissionId(),
                Boolean.TRUE.equals(request.alternateCost()));
    }

    private static Source sourceOf(BeginCastRequest request) {
        boolean graveyard = Boolean.TRUE.equals(request.fromGraveyard()) || Boolean.TRUE.equals(request.flashback());
        boolean libraryTop = Boolean.TRUE.equals(request.fromLibraryTop());
        int zones = (request.handOwnerId() != null ? 1 : 0) + (request.commandCardId() != null ? 1 : 0)
                + (graveyard ? 1 : 0) + (request.fromExileCardId() != null ? 1 : 0) + (libraryTop ? 1 : 0);
        if (zones > 1) {
            throw new IllegalArgumentException("A card is cast from one zone");
        }
        if (graveyard) {
            // Playing a land from a graveyard is a special action (CR 116.2a); a cast names one of these ways.
            boolean cast = Boolean.TRUE.equals(request.flashback()) || Boolean.TRUE.equals(request.adventure())
                    || Boolean.TRUE.equals(request.faceDown())
                    || HandAlternativeCost.Source.GRANTED_DISCARD.id().equals(request.alternativeCostId());
            return new Source.Graveyard(request.cardIndex(), !cast);
        }
        if (request.commandCardId() != null) {
            return new Source.Command(request.commandCardId());
        }
        if (request.fromExileCardId() != null) {
            return new Source.Exile(request.fromExileCardId());
        }
        return libraryTop ? new Source.LibraryTop(request.libraryOwnerId())
                : new Source.Hand(request.cardIndex(), request.handOwnerId());
    }

    /** This way with the face left to be asked. */
    public CastStart askingFace() {
        return as(null);
    }

    /** This way, casting or playing the card as {@code face}. */
    public CastStart as(CastOption.Face face) {
        return new CastStart(source, face, alternativeCostId, castPermissionId, forcesAlternativeCost);
    }

    /** This way, paying the alternative cost {@code alternativeCostId}, none when {@code null}. */
    public CastStart payingAlternativeCost(String alternativeCostId) {
        return new CastStart(source, face, alternativeCostId, castPermissionId, forcesAlternativeCost);
    }

    /** This way, through the permission {@code castPermissionId}. */
    public CastStart throughPermission(String castPermissionId) {
        return new CastStart(source, face, alternativeCostId, castPermissionId, forcesAlternativeCost);
    }

    /** This way, paying the card's one alternative cost without naming it. */
    public CastStart forcingAlternativeCost() {
        return new CastStart(source, face, alternativeCostId, castPermissionId, true);
    }
}
