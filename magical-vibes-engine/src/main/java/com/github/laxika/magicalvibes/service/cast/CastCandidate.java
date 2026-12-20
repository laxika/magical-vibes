package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.Objects;
import java.util.UUID;

/**
 * A spell some player could begin to cast, or a land they could play, as {@link CastLegality} and
 * {@link LandPlayLegality} judge it: who casts it, the characteristics it is judged by, the zone it is cast from, whose
 * that zone is and, for a cast already under way, the source the cast names. {@code face} is the face, half or
 * Adventure cast, each judged by its own characteristics (CR 709.3a, 712.8c, 716.3a), or a face-down spell's
 * characteristics. {@code zone} is {@link Zone#HAND} for a cast from a hand and {@link Zone#COMMAND} for a commander
 * cast from the command zone; land plays and casts from other zones are judged from the zone they are made from.
 * {@code zoneOwnerId} is the player whose hand, graveyard or library it is in: the caster themselves, or another
 * player whose hand they cast from under Sen Triplets. {@code source} is the cast source a cast from somewhere other
 * than a hand or the command zone names ({@link CastSource}): an effect resolving that makes or allows the cast, a
 * permission to cast from the top of a library or a graveyard permission, which change when the spell may be cast. It
 * is {@code null} for a cast from a hand or the command zone and for what availability judges.
 *
 * @param playerId    the player who would cast the spell or play the land
 * @param face        the characteristics the spell or land is judged by
 * @param zone        the zone it is cast or played from
 * @param zoneOwnerId the player whose zone that is; the caster when {@code null}
 * @param source      the cast source a cast under way names, or {@code null}
 */
public record CastCandidate(UUID playerId, Card face, Zone zone, UUID zoneOwnerId, CastSource source) {

    public CastCandidate {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(face, "face");
        Objects.requireNonNull(zone, "zone");
        if (zoneOwnerId == null) {
            zoneOwnerId = playerId;
        }
    }

    /** A candidate in {@code zoneOwnerId}'s zone, with no cast source. */
    public CastCandidate(UUID playerId, Card face, Zone zone, UUID zoneOwnerId) {
        this(playerId, face, zone, zoneOwnerId, null);
    }

    /** A candidate in its caster's own zone. */
    public CastCandidate(UUID playerId, Card face, Zone zone) {
        this(playerId, face, zone, playerId, null);
    }

    /** Whether it is cast or played from a hand other than its caster's own (Sen Triplets). */
    public boolean fromAnotherPlayersHand() {
        return zone == Zone.HAND && !zoneOwnerId.equals(playerId);
    }

    /** Whether an effect makes or allows the cast while it resolves (CR 608.2g). */
    public boolean duringResolution() {
        return source != null && source.resolution() != null;
    }

    /** This candidate judged by {@code otherFace}'s characteristics, from the same zone. */
    public CastCandidate withFace(Card otherFace) {
        return new CastCandidate(playerId, otherFace, zone, zoneOwnerId, source);
    }
}
