package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Parameter object for initiating a library search interaction.
 * Use the static {@link #builder(UUID, List)} method to construct instances.
 *
 * <p>A search only finds: each card it finds stays where it is, and when the search is over all of them are recorded as
 * the parked entry's {@code StepKind.SEARCH} step. The effect's following steps move them and shuffle.
 *
 * @param onlyChooses whether nothing is searched: the resolving effect only asks which of these cards its player chooses,
 *                    and is resolved again with the answer ({@link GameData#answerCardPicks}); what applies to searching
 *                    a library doesn't apply ({@link #choosing})
 */
public record LibrarySearchParams(
        UUID playerId,
        UUID decisionPlayerId,
        List<Card> cards,
        boolean canFailToFind,
        UUID targetPlayerId,
        int remainingCount,
        SearchLimits limits,
        List<Card> found,
        List<SearchPart> laterParts,
        List<Card> sourceCards,
        boolean withoutLibrary,
        boolean onlyChooses,
        String prompt,
        int topLibraryCardLimit,
        boolean allowCastFromLibraryWhileSearching,
        Set<UUID> castOnlyCardIds
) {
    public LibrarySearchParams {
        if (limits == null) {
            limits = SearchLimits.NONE;
        }
        found = found == null ? List.of() : List.copyOf(found);
        laterParts = laterParts == null ? List.of() : List.copyOf(laterParts);
        castOnlyCardIds = castOnlyCardIds == null ? Set.of() : Set.copyOf(castOnlyCardIds);
    }

    /**
     * What asks {@code playerId} which of {@code cards}, of {@code libraryOwnerId}'s library, they choose, for a resolving
     * effect that waits for the answer; {@code mayChooseNone} lets them choose none.
     */
    public static LibrarySearchParams choosing(UUID playerId, UUID libraryOwnerId, List<Card> cards,
                                               List<Card> lookedAt, boolean mayChooseNone, String prompt) {
        return builder(playerId, cards)
                .canFailToFind(mayChooseNone)
                .targetPlayerId(libraryOwnerId)
                .sourceCards(lookedAt)
                .onlyChooses(true)
                .prompt(prompt)
                .build();
    }

    /** What the searcher is asked as this part of the search begins. */
    public String partPrompt() {
        return partPrompt(prompt, remainingCount);
    }

    /** {@code prompt} for a part that finds up to {@code count} cards. */
    public static String partPrompt(String prompt, int count) {
        return prompt + (count != 1 ? " (" + count + " remaining)." : ".");
    }

    /** The player whose library is searched: the searcher, unless the search is of another player's. */
    public UUID libraryOwnerId() {
        return targetPlayerId != null ? targetPlayerId : playerId;
    }

    /** Whether the searcher searches their own library. */
    public boolean searchesOwnLibrary() {
        return libraryOwnerId().equals(playerId);
    }

    public static Builder builder(UUID playerId, List<Card> cards) {
        return new Builder(playerId, cards);
    }

    /** A builder that starts from these parameters, for a search that goes on with some of them changed. */
    public Builder toBuilder() {
        return new Builder(this);
    }

    /** Returns a copy with a different searchable card list (all other fields unchanged). */
    public LibrarySearchParams withCards(List<Card> newCards) {
        return toBuilder().cards(newCards).build();
    }

    /** The same search, which may or may not end with no card found. */
    public LibrarySearchParams withCanFailToFind(boolean mayFindNothing) {
        return toBuilder().canFailToFind(mayFindNothing).build();
    }

    /** Marks cards offered only to be cast during the search; choosing one casts it instead of finding it. */
    public LibrarySearchParams withCastOnlyCardIds(Set<UUID> ids) {
        return toBuilder().castOnlyCardIds(ids).build();
    }

    public LibrarySearchParams withAllowCastFromLibraryWhileSearching(boolean allow) {
        return toBuilder().allowCastFromLibraryWhileSearching(allow).build();
    }

    public LibrarySearchParams withDecisionPlayerId(UUID decisionPlayerId) {
        return toBuilder().decisionPlayerId(decisionPlayerId).build();
    }

    public static class Builder {
        private final UUID playerId;
        private UUID decisionPlayerId;
        private List<Card> cards;
        private boolean canFailToFind;
        private UUID targetPlayerId;
        private int remainingCount;
        private SearchLimits limits = SearchLimits.NONE;
        private List<Card> found = List.of();
        private List<SearchPart> laterParts = List.of();
        private List<Card> sourceCards;
        private boolean withoutLibrary;
        private boolean onlyChooses;
        private String prompt;
        private int topLibraryCardLimit;
        private boolean allowCastFromLibraryWhileSearching;
        private Set<UUID> castOnlyCardIds = Set.of();

        private Builder(UUID playerId, List<Card> cards) {
            this.playerId = playerId;
            this.cards = cards;
        }

        private Builder(LibrarySearchParams params) {
            this.playerId = params.playerId;
            this.decisionPlayerId = params.decisionPlayerId;
            this.cards = params.cards;
            this.canFailToFind = params.canFailToFind;
            this.targetPlayerId = params.targetPlayerId;
            this.remainingCount = params.remainingCount;
            this.limits = params.limits;
            this.found = params.found;
            this.laterParts = params.laterParts;
            this.sourceCards = params.sourceCards;
            this.withoutLibrary = params.withoutLibrary;
            this.onlyChooses = params.onlyChooses;
            this.prompt = params.prompt;
            this.topLibraryCardLimit = params.topLibraryCardLimit;
            this.allowCastFromLibraryWhileSearching = params.allowCastFromLibraryWhileSearching;
            this.castOnlyCardIds = params.castOnlyCardIds;
        }

        public Builder limits(SearchLimits limits) {
            this.limits = limits;
            return this;
        }

        /** The cards this search or look has already found, for its limits and for what is done with all of them. */
        public Builder found(List<Card> found) {
            this.found = found;
            return this;
        }

        /** What a search that only selects goes on to look for after the part these parameters offer. */
        public Builder laterParts(List<SearchPart> laterParts) {
            this.laterParts = laterParts;
            return this;
        }

        public Builder cards(List<Card> cards) {
            this.cards = cards;
            return this;
        }

        public Builder castOnlyCardIds(Set<UUID> castOnlyCardIds) {
            this.castOnlyCardIds = castOnlyCardIds;
            return this;
        }

        public Builder canFailToFind(boolean canFailToFind) {
            this.canFailToFind = canFailToFind;
            return this;
        }

        public Builder targetPlayerId(UUID targetPlayerId) {
            this.targetPlayerId = targetPlayerId;
            return this;
        }

        public Builder decisionPlayerId(UUID decisionPlayerId) {
            this.decisionPlayerId = decisionPlayerId;
            return this;
        }

        public Builder remainingCount(int remainingCount) {
            this.remainingCount = remainingCount;
            return this;
        }

        public Builder sourceCards(List<Card> sourceCards) {
            this.sourceCards = sourceCards;
            return this;
        }

        /** Only other zones than the library are searched: nothing that is about searching a library applies. */
        public Builder withoutLibrary(boolean withoutLibrary) {
            this.withoutLibrary = withoutLibrary;
            return this;
        }

        private Builder onlyChooses(boolean onlyChooses) {
            this.onlyChooses = onlyChooses;
            return this;
        }

        public Builder prompt(String prompt) {
            this.prompt = prompt;
            return this;
        }

        public Builder topLibraryCardLimit(int topLibraryCardLimit) {
            this.topLibraryCardLimit = topLibraryCardLimit;
            return this;
        }

        public Builder allowCastFromLibraryWhileSearching(boolean allowCastFromLibraryWhileSearching) {
            this.allowCastFromLibraryWhileSearching = allowCastFromLibraryWhileSearching;
            return this;
        }

        public LibrarySearchParams build() {
            return new LibrarySearchParams(
                    playerId, decisionPlayerId, cards, canFailToFind, targetPlayerId, remainingCount,
                    limits, found, laterParts, sourceCards, withoutLibrary, onlyChooses, prompt,
                    topLibraryCardLimit, allowCastFromLibraryWhileSearching, castOnlyCardIds);
        }
    }
}
