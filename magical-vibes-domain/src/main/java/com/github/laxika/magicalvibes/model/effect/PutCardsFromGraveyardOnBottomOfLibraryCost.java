package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;

/**
 * "Put N cards from your graveyard on the bottom of your library": a cost of {@code count} cards from the payer's own
 * graveyard, unpayable when it holds fewer. "Put two cards from a single graveyard on the bottom of their owner's
 * library" ({@link #fromSingleGraveyard}, a cumulative upkeep cost paid once for each age counter, CR 702.24a) takes
 * each payment's cards from any one graveyard, a different one for each payment if the payer likes (Jötun Grunt's
 * ruling); it is a resolution-time payment only, never an activation cost.
 *
 * @param count               how many cards each payment puts on the bottom
 * @param payments            how many payments: 1 for the payer's own graveyard
 * @param fromSingleGraveyard whether each payment's cards come from any one graveyard rather than the payer's own
 */
public record PutCardsFromGraveyardOnBottomOfLibraryCost(int count, int payments, boolean fromSingleGraveyard)
        implements CostEffect {

    public PutCardsFromGraveyardOnBottomOfLibraryCost {
        if (count <= 0) {
            throw new IllegalArgumentException("count must be positive");
        }
        if (payments <= 0) {
            throw new IllegalArgumentException("payments must be positive");
        }
        if (payments > 1 && !fromSingleGraveyard) {
            throw new IllegalArgumentException("Only a single-graveyard cost is paid several times");
        }
    }

    /** "Put {@code count} cards from your graveyard on the bottom of your library". */
    public PutCardsFromGraveyardOnBottomOfLibraryCost(int count) {
        this(count, 1, false);
    }

    /**
     * "Put {@code count} cards from a single graveyard on the bottom of their owner's library", {@code payments}
     * times, each payment from one graveyard.
     */
    public static PutCardsFromGraveyardOnBottomOfLibraryCost fromSingleGraveyard(int count, int payments) {
        return new PutCardsFromGraveyardOnBottomOfLibraryCost(count, payments, true);
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.NOT_FOR_SPELLS;
    }
}
