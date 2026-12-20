package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.Objects;
import java.util.UUID;

/**
 * A spell some player could begin to cast, as {@link CastLegality} judges it: who casts it, the characteristics it is
 * judged by and the zone it is cast from. {@code face} is the face, half or Adventure cast, each judged by its own
 * characteristics (CR 709.3a, 712.8c, 716.3a), or a face-down spell's characteristics. {@code zone} is
 * {@link Zone#HAND} for a cast from the hand the caster casts from (their own, or another player's under Sen Triplets)
 * and {@link Zone#COMMAND} for a commander cast from the command zone; casts from other zones are judged where they are
 * cast for now.
 *
 * @param playerId the player who would cast the spell
 * @param face     the characteristics the spell is judged by
 * @param zone     the zone it is cast from
 */
public record CastCandidate(UUID playerId, Card face, Zone zone) {

    public CastCandidate {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(face, "face");
        Objects.requireNonNull(zone, "zone");
    }
}
