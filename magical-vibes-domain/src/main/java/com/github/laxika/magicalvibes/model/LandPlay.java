package com.github.laxika.magicalvibes.model;

import java.util.UUID;

/**
 * The play a land enters the battlefield by (CR 305.1), which its entry carries so that it is reported as played when
 * it enters, whatever its entering asks first.
 *
 * @param playerId                the player who plays it
 * @param zone                    the zone it is played from
 * @param exiledSourcePermanentId for a land played from exile, the permanent it was exiled with, or {@code null}
 * @param exiledCopyScopeId       for a land played from exile, the copy effect whose ability exiled it with
 *                                {@code exiledSourcePermanentId} (CR 607.1, 707.7)
 * @param fromAnotherPlayersHand  whether it is played from a hand that isn't its player's (Sen Triplets)
 */
public record LandPlay(UUID playerId, Zone zone, UUID exiledSourcePermanentId, UUID exiledCopyScopeId,
                       boolean fromAnotherPlayersHand) {

    /** A play from {@code zone}, a hand being the player's own. */
    public static LandPlay from(UUID playerId, Zone zone) {
        return new LandPlay(playerId, zone, null, null, false);
    }

    /** A play from a hand, the player's own unless {@code anotherPlayers}. */
    public static LandPlay fromHand(UUID playerId, boolean anotherPlayers) {
        return new LandPlay(playerId, Zone.HAND, null, null, anotherPlayers);
    }

    /** A play of the exiled card {@code entry}. */
    public static LandPlay fromExile(UUID playerId, ExiledCardEntry entry) {
        return new LandPlay(playerId, Zone.EXILE, entry.sourcePermanentId(), entry.copyScopeId(), false);
    }
}
