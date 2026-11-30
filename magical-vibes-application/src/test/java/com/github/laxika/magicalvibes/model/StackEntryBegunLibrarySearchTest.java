package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit tests for {@link StackEntry#recordBegunLibrarySearch} and {@link StackEntry#begunLibrarySearch}. */
class StackEntryBegunLibrarySearchTest {

    private static final UUID SEARCHER = UUID.randomUUID();
    private static final UUID OPPONENT = UUID.randomUUID();

    private final StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), SEARCHER, "test",
            List.of());

    @Test
    @DisplayName("An entry that began no search has none for any searcher and library")
    void noBegunSearch() {
        assertThat(entry.begunLibrarySearch(SEARCHER, SEARCHER)).isNull();
        assertThat(entry.getBegunLibrarySearches()).isEmpty();
    }

    @Test
    @DisplayName("A begun search is found by its searcher and library only")
    void findsTheSearchOfThatSearcherAndLibrary() {
        UUID topCard = UUID.randomUUID();
        LibrarySearchScope own = new LibrarySearchScope(SEARCHER, SEARCHER, Set.of(topCard));
        entry.recordBegunLibrarySearch(own);

        assertThat(entry.begunLibrarySearch(SEARCHER, SEARCHER)).isEqualTo(own);
        assertThat(entry.begunLibrarySearch(SEARCHER, OPPONENT)).isNull();
        assertThat(entry.begunLibrarySearch(OPPONENT, SEARCHER)).isNull();
    }

    @Test
    @DisplayName("A later search of the same library by the same searcher replaces the earlier one; others are kept")
    void laterSearchReplacesTheEarlierOne() {
        LibrarySearchScope opponentsLibrary = new LibrarySearchScope(SEARCHER, OPPONENT, Set.of());
        entry.recordBegunLibrarySearch(new LibrarySearchScope(SEARCHER, SEARCHER, Set.of(UUID.randomUUID())));
        entry.recordBegunLibrarySearch(opponentsLibrary);
        LibrarySearchScope wholeLibrary = new LibrarySearchScope(SEARCHER, SEARCHER, null);
        entry.recordBegunLibrarySearch(wholeLibrary);

        assertThat(entry.begunLibrarySearch(SEARCHER, SEARCHER)).isEqualTo(wholeLibrary);
        assertThat(entry.begunLibrarySearch(SEARCHER, SEARCHER).searchableCardIds()).isNull();
        assertThat(entry.getBegunLibrarySearches()).containsExactlyInAnyOrder(opponentsLibrary, wholeLibrary);
    }

    @Test
    @DisplayName("A copy of the entry keeps its begun searches, and one begun on the copy stays on the copy")
    void copyKeepsBegunSearchesIndependently() {
        LibrarySearchScope own = new LibrarySearchScope(SEARCHER, SEARCHER, Set.of(UUID.randomUUID()));
        entry.recordBegunLibrarySearch(own);

        StackEntry copy = new StackEntry(entry);
        copy.recordBegunLibrarySearch(new LibrarySearchScope(SEARCHER, OPPONENT, null));

        assertThat(copy.getBegunLibrarySearches()).hasSize(2);
        assertThat(entry.getBegunLibrarySearches()).containsExactly(own);
    }
}
