package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.UUID;

/**
 * A player's request to turn a face-down permanent they control face up (CR 116.2b, 702.37e), kept while something it
 * depends on is asked and made again with the answer.
 *
 * @param permanentId      the face-down permanent
 * @param handCardIndex    the hand card named for its morph cost (to reveal or discard), or {@code null}
 * @param costPermanentIds the permanents named for its morph cost (to sacrifice or return)
 * @param xValue           the X chosen, or {@code null} while it isn't
 * @param payMorphCost     the payment method picked: the morph or disguise cost, or the mana cost of a manifested or
 *                         cloaked card (CR 701.40c, 701.58c); {@code null} when none was picked
 */
public record TurnFaceUpRequest(UUID permanentId, Integer handCardIndex, List<UUID> costPermanentIds, Integer xValue,
                                Boolean payMorphCost) {

    public TurnFaceUpRequest {
        costPermanentIds = costPermanentIds == null ? List.of() : List.copyOf(costPermanentIds);
    }

    /** A request that names nothing but the permanent. */
    public static TurnFaceUpRequest of(UUID permanentId) {
        return new TurnFaceUpRequest(permanentId, null, List.of(), null, null);
    }

    public TurnFaceUpRequest withXValue(int xValue) {
        return new TurnFaceUpRequest(permanentId, handCardIndex, costPermanentIds, xValue, payMorphCost);
    }

    public TurnFaceUpRequest withPayMorphCost(Boolean payMorphCost) {
        return new TurnFaceUpRequest(permanentId, handCardIndex, costPermanentIds, xValue, payMorphCost);
    }
}
