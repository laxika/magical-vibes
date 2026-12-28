package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.EntersTappedUnlessEffect;
import java.util.Map;

/**
 * How a permanent enters, settled before it does: every replacement that modifies its entry is applied to it and every
 * choice about it is made (CR 614.12, 614.12a). Permanents that enter together are all settled before any of them moves.
 *
 * @param countersBeforeEntry  the counters it had before its entry replacements applied
 * @param landEquilibriums     how many Land Equilibriums have who puts it there sacrifice a land once it has entered
 * @param entersTappedUnless   its own "enters tapped unless" replacement its controller may still answer, or {@code null}
 */
public record SettledEntry(Fate fate, Map<CounterType, Integer> countersBeforeEntry, int landEquilibriums,
                           EntersTappedUnlessEffect entersTappedUnless) {

    /** What becomes of a permanent that was to enter. One that {@link #STAYS_OUT} doesn't move. */
    public enum Fate { ENTERS, EXILED, SHUFFLED_INTO_LIBRARY, STAYS_OUT }

    public SettledEntry {
        countersBeforeEntry = Map.copyOf(countersBeforeEntry);
    }

    /** The entry of a permanent that goes elsewhere, or nowhere, instead of entering. */
    public static SettledEntry elsewhere(Fate fate) {
        return new SettledEntry(fate, Map.of(), 0, null);
    }
}
