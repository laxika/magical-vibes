package com.github.laxika.magicalvibes.model;

import java.util.List;

/**
 * Where a battlefield-entry batch stands as {@code member} is placed, kept by the entry so the batch goes on from there
 * when a choice about how the member enters pauses it (which of two effects changes its counters first, CR 616.1).
 *
 * @param before            the members placed before it, each with its permanent
 * @param after             the members to place after it, still in their zones
 * @param libraryRemainders what goes back into libraries once every member is placed
 */
public record BattlefieldEntryBatchPlace(BattlefieldEntryCard member, List<BattlefieldEntryCard> before,
                                         List<BattlefieldEntryCard> after,
                                         List<BattlefieldEntryLibraryRemainder> libraryRemainders) {

    public BattlefieldEntryBatchPlace {
        before = List.copyOf(before);
        after = List.copyOf(after);
        libraryRemainders = List.copyOf(libraryRemainders);
    }
}
