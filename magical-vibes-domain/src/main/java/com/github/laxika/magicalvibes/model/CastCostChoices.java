package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.UUID;

/**
 * The objects a cast from exile or from the top of a library names to pay its additional costs, announced with the cast
 * (CR 601.2b) and read from the same request fields a cast from hand uses. Each filled-in field also announces which
 * alternative of an "[A] or [B]" additional cost is paid: {@code sacrificePermanentId} a sacrifice, a blight or the
 * Food of a forage; {@code sacrificePermanentIds} the permanents a tap alternative taps;
 * {@code exileGraveyardCardIndices} the graveyard cards a graveyard-exile alternative or a forage exiles;
 * {@code discardHandCardIndex} a discard; {@code payLifeForAdditionalCost} the life alternative. With none filled in,
 * the mana alternative is paid.
 */
public record CastCostChoices(UUID sacrificePermanentId, List<UUID> sacrificePermanentIds,
                              List<Integer> exileGraveyardCardIndices, Integer discardHandCardIndex,
                              boolean payLifeForAdditionalCost) {

    /** No objects named: an "[A] or [B]" cost pays its mana alternative, else its life one. */
    public static final CastCostChoices NONE = new CastCostChoices(null, List.of(), List.of(), null, false);

    public CastCostChoices {
        sacrificePermanentIds = sacrificePermanentIds == null ? List.of() : List.copyOf(sacrificePermanentIds);
        exileGraveyardCardIndices = exileGraveyardCardIndices == null ? List.of()
                : List.copyOf(exileGraveyardCardIndices);
    }

    /** Only the hand card discarded for a "discard a card or [B]" cost; null names none. */
    public static CastCostChoices discarding(Integer discardHandCardIndex) {
        return new CastCostChoices(null, List.of(), List.of(), discardHandCardIndex, false);
    }

    /** Whether no field is filled in. */
    public boolean isEmpty() {
        return sacrificePermanentId == null && sacrificePermanentIds.isEmpty() && exileGraveyardCardIndices.isEmpty()
                && discardHandCardIndex == null && !payLifeForAdditionalCost;
    }
}
