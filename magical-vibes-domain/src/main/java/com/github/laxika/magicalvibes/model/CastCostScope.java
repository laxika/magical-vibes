package com.github.laxika.magicalvibes.model;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What the spell being cast keeps on {@link GameData} for the cost modifiers that price it while it is cast
 * (CR 601.2f): they are read deep in cost-modifier and amount code that sees only the game, not the cast. The cast
 * opens one ({@link GameData#castInProgress}) as it begins and drops it as it ends, whether it was cast, stopped to ask
 * a question or failed; with none open every value reads as empty ({@link GameData#beholdCostWaivedCardId()},
 * {@link GameData#flashSurchargeCardId()}, {@link GameData#castCostMinimumManaOffset()},
 * {@link GameData#currentCastSacrificedPermanentIds()}).
 */
public final class CastCostScope {

    /** The spell whose explicit "behold a [subtype] or pay {N}" cost the cast request waived, or null. */
    public UUID beholdCostWaivedCardId;
    /**
     * The card cast through its own "as though it had flash if you pay {N} more" ({@link FlashSurchargeCast}), so
     * its total cost includes that {N} (CR 601.2f); null otherwise.
     */
    public UUID flashSurchargeCardId;
    /**
     * Mana of the spell's other cost components that count toward a minimum-total-cost effect (Trinisphere): the
     * additional costs paid with mana (kicker, buyback, escalate) add to the total cost, while a Phyrexian symbol paid
     * with life subtracts from it.
     */
    public int minimumManaOffset;
    /** The cards of the permanents the cast sacrifices to reduce its cost. */
    public final Set<UUID> sacrificedPermanentIds = ConcurrentHashMap.newKeySet();

    /** An independent copy of this scope, for a simulation copy of the game. */
    public CastCostScope copy() {
        CastCostScope copy = new CastCostScope();
        copy.beholdCostWaivedCardId = beholdCostWaivedCardId;
        copy.flashSurchargeCardId = flashSurchargeCardId;
        copy.minimumManaOffset = minimumManaOffset;
        copy.sacrificedPermanentIds.addAll(sacrificedPermanentIds);
        return copy;
    }
}
