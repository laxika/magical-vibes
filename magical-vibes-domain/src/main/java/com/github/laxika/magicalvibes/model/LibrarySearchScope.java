package com.github.laxika.magicalvibes.model;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * The library cards a search fixed as it began, kept on the resolving {@link StackEntry} so that a later part of the
 * same search (several "search ... for" instructions before one shuffle, CR 701.23h) looks through the same cards:
 * the top cards an opponent's Aven Mindcensor limits it to stay the same for the whole search (its ruling), and
 * finding a card doesn't bring the next one into it.
 *
 * @param searcherId        the player searching
 * @param libraryOwnerId    the player whose library is searched
 * @param searchableCardIds the library cards the search can find, or {@code null} for the whole library
 */
public record LibrarySearchScope(UUID searcherId, UUID libraryOwnerId, Set<UUID> searchableCardIds) {

    public LibrarySearchScope {
        Objects.requireNonNull(searcherId, "searcherId");
        Objects.requireNonNull(libraryOwnerId, "libraryOwnerId");
        searchableCardIds = searchableCardIds == null ? null : Set.copyOf(searchableCardIds);
    }

    /** Whether this is the scope of {@code searcherId}'s search of {@code libraryOwnerId}'s library. */
    public boolean isSearchOf(UUID searcherId, UUID libraryOwnerId) {
        return this.searcherId.equals(searcherId) && this.libraryOwnerId.equals(libraryOwnerId);
    }
}
