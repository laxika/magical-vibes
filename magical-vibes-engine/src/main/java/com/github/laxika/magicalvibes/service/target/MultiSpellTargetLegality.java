package com.github.laxika.magicalvibes.service.target;

import java.util.List;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * A target-group spell's target legality split for choosing new targets (CR 115.7d, 707.10c): whether one
 * position accepts a target on its own, which positions must hold different targets (CR 115.3), and whether a
 * whole list meets the constraints between positions. An unchanged target stays even if it has become illegal, so
 * a caller judges only the changed positions with {@link #allowsAt}.
 *
 * <p>Built by {@link TargetLegalityService#multiSpellTargetLegality} for one game state; it reads the live game, so
 * it is not kept across changes to it.</p>
 */
public final class MultiSpellTargetLegality {

    /** The distinct scope of a position that may share its target with any other position. */
    public static final int NO_DISTINCT_SCOPE = -1;

    private final BiPredicate<Integer, UUID> position;
    private final Predicate<List<UUID>> together;
    private final int[] distinctScopes;

    /**
     * @param position       whether a target is legal at a position on its own
     * @param together       whether a whole list meets the constraints between positions
     * @param distinctScopes each position's distinct scope, or {@link #NO_DISTINCT_SCOPE}
     */
    public MultiSpellTargetLegality(BiPredicate<Integer, UUID> position, Predicate<List<UUID>> together,
                                    int[] distinctScopes) {
        this.position = position;
        this.together = together;
        this.distinctScopes = distinctScopes.clone();
    }

    /** Whether {@code targetId} is a legal target for {@code position} on its own, apart from the other targets. */
    public boolean allowsAt(int position, UUID targetId) {
        return this.position.test(position, targetId);
    }

    /**
     * Whether {@code targetIds} meets the constraints between positions: the target count, distinct targets where
     * they must differ and the spell's multi-target constraint. Each position's own legality is not checked.
     */
    public boolean allowsTogether(List<UUID> targetIds) {
        return together.test(targetIds);
    }

    /**
     * The scope {@code position} shares with the positions whose targets must differ from its target, or
     * {@link #NO_DISTINCT_SCOPE}. Two positions with the same scope can't hold the same target.
     */
    public int distinctScope(int position) {
        return position < distinctScopes.length ? distinctScopes[position] : NO_DISTINCT_SCOPE;
    }
}
