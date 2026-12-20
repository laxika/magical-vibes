package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.Objects;
import java.util.UUID;

/**
 * A spell some player could begin to cast, or a land they could play, as {@link CastLegality} and
 * {@link LandPlayLegality} judge it: who casts it, the characteristics it is judged by, the zone it is cast from and
 * whose that zone is. {@code face} is the face, half or Adventure cast, each judged by its own characteristics
 * (CR 709.3a, 712.8c, 716.3a), or a face-down spell's characteristics. {@code zone} is {@link Zone#HAND} for a cast
 * from a hand and {@link Zone#COMMAND} for a commander cast from the command zone; land plays are judged from every
 * zone a land is played from. {@code zoneOwnerId} is the player whose hand, graveyard or library it is in: the caster
 * themselves, or another player whose hand they cast from under Sen Triplets.
 *
 * @param playerId    the player who would cast the spell or play the land
 * @param face        the characteristics the spell or land is judged by
 * @param zone        the zone it is cast or played from
 * @param zoneOwnerId the player whose zone that is; the caster when {@code null}
 */
public record CastCandidate(UUID playerId, Card face, Zone zone, UUID zoneOwnerId) {

    public CastCandidate {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(face, "face");
        Objects.requireNonNull(zone, "zone");
        if (zoneOwnerId == null) {
            zoneOwnerId = playerId;
        }
    }

    /** A candidate in its caster's own zone. */
    public CastCandidate(UUID playerId, Card face, Zone zone) {
        this(playerId, face, zone, playerId);
    }

    /** Whether it is cast or played from a hand other than its caster's own (Sen Triplets). */
    public boolean fromAnotherPlayersHand() {
        return zone == Zone.HAND && !zoneOwnerId.equals(playerId);
    }

    /** This candidate judged by {@code otherFace}'s characteristics, from the same zone. */
    public CastCandidate withFace(Card otherFace) {
        return new CastCandidate(playerId, otherFace, zone, zoneOwnerId);
    }
}
