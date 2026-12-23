package com.github.laxika.magicalvibes.service.target;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * A spell's or division's target legality split for choosing new targets (CR 115.7d, 707.10c): whether one
 * position accepts a target on its own, which positions must hold different targets (CR 115.3), and whether a
 * list meets the constraints between positions. An unchanged target stays even if it has become illegal, so a
 * caller judges only the changed positions with {@link #allowsAt}, and with {@link #allowsChanged} only the
 * constraint violations a changed position takes part in.
 *
 * <p>A constraint between positions is either judged pair by pair ({@link #allowsPair}: shared or different types,
 * names, mana values, toughness or controllers, and the constraints relating each later target to the first), or on
 * the whole list (type quotas, a total mana value, a target for each opponent).</p>
 *
 * <p>Built by {@link TargetLegalityService#newTargetLegality} for one game state; it reads the live game, so
 * it is not kept across changes to it.</p>
 */
public final class MultiSpellTargetLegality {

    /** The distinct scope of a position that may share its target with any other position. */
    public static final int NO_DISTINCT_SCOPE = -1;

    /** Whether two positions' targets meet the spell's pairwise constraint. */
    @FunctionalInterface
    public interface PairCheck {

        /** Whether the targets at {@code first} and {@code second} ({@code first < second}) can be chosen together. */
        boolean allows(int first, UUID firstTarget, int second, UUID secondTarget);
    }

    private final BiPredicate<Integer, UUID> position;
    private final Predicate<List<UUID>> wholeList;
    private final PairCheck pair;
    private final int[] distinctScopes;

    /**
     * @param position       whether a target is legal at a position on its own
     * @param wholeList      whether a whole list meets the constraints judged on the whole list
     * @param pair           whether two positions' targets meet the pairwise constraint
     * @param distinctScopes each position's distinct scope, or {@link #NO_DISTINCT_SCOPE}
     */
    public MultiSpellTargetLegality(BiPredicate<Integer, UUID> position, Predicate<List<UUID>> wholeList,
                                    PairCheck pair, int[] distinctScopes) {
        this.position = position;
        this.wholeList = wholeList;
        this.pair = pair;
        this.distinctScopes = distinctScopes.clone();
    }

    /** A legality whose constraints between positions are all judged on the whole list. */
    public MultiSpellTargetLegality(BiPredicate<Integer, UUID> position, Predicate<List<UUID>> wholeList,
                                    int[] distinctScopes) {
        this(position, wholeList, (first, firstTarget, second, secondTarget) -> true, distinctScopes);
    }

    /** Whether {@code targetId} is a legal target for {@code position} on its own, apart from the other targets. */
    public boolean allowsAt(int position, UUID targetId) {
        return this.position.test(position, targetId);
    }

    /**
     * Whether {@code targetIds} meets every constraint between positions: distinct targets where they must differ
     * and the spell's multi-target constraint. Each position's own legality is not checked.
     */
    public boolean allowsTogether(List<UUID> targetIds) {
        return allowsChanged(targetIds, IntStream.range(0, targetIds.size()).boxed().collect(Collectors.toSet()));
    }

    /**
     * Whether {@code targetIds}, in which the positions in {@code changed} hold new targets, can be the spell's
     * targets (CR 115.7d): the constraints judged on the whole list must hold, and distinctness (CR 115.3) and a
     * pairwise constraint must hold for every pair with a changed position. Pairs of unchanged
     * targets may stay as they are, even if they break it.
     */
    public boolean allowsChanged(List<UUID> targetIds, Set<Integer> changed) {
        if (!wholeList.test(targetIds)) {
            return false;
        }
        for (int second = 1; second < targetIds.size(); second++) {
            for (int first = 0; first < second; first++) {
                if ((changed.contains(first) || changed.contains(second))
                        && (mustDiffer(first, second) && targetIds.get(first).equals(targetIds.get(second))
                        || !allowsPair(first, targetIds.get(first), second, targetIds.get(second)))) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Whether the targets at {@code first} and {@code second} ({@code first < second}) meet the spell's pairwise
     * constraint, apart from the other targets.
     */
    public boolean allowsPair(int first, UUID firstTarget, int second, UUID secondTarget) {
        return pair.allows(first, firstTarget, second, secondTarget);
    }

    /**
     * The scope {@code position} shares with the positions whose targets must differ from its target, or
     * {@link #NO_DISTINCT_SCOPE}. Two positions with the same scope can't hold the same target.
     */
    public int distinctScope(int position) {
        return position < distinctScopes.length ? distinctScopes[position] : NO_DISTINCT_SCOPE;
    }

    private boolean mustDiffer(int first, int second) {
        return distinctScope(first) != NO_DISTINCT_SCOPE && distinctScope(first) == distinctScope(second);
    }
}
