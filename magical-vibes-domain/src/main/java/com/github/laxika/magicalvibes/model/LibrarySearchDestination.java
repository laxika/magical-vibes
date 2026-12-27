package com.github.laxika.magicalvibes.model;

public enum LibrarySearchDestination {
    HAND,
    /** The found cards are revealed and stay in the library, which is then shuffled ({@code SearchLibraryEffect}). */
    REVEAL_ONLY,
    /**
     * The found cards stay in the library, for later steps of the resolution to move
     * ({@link LibrarySearchParams#onlySelects()}). On an effect it is a search whose own text does nothing more with
     * them: neither revealed nor moved nor shuffled in by the search.
     */
    KEEP_IN_LIBRARY,
    /**
     * No search at all: a step of the resolution that chooses among cards its player looked at or was shown asks through
     * the search window ({@code ChooseCardEffect.pickingInSearchWindow}, {@link LibrarySearchParams#onlyChooses()}).
     * Nothing moves, and what applies to searching a library doesn't apply.
     */
    CHOOSE_FOR_STEP,
    BATTLEFIELD,
    BATTLEFIELD_TAPPED,
    EXILE_IMPRINT,
    EXILE,
    /** The cards are exiled "with" the source permanent of the effect ({@code SeekLibraryEffect}, {@code SearchLibraryEffect}). */
    EXILE_WITH_SOURCE,
    /** Exile any number of matching cards and grant permission to cast each until end of turn. */
    EXILE_PLAYABLE_ANY_NUMBER,
    /**
     * Exile the chosen looked-at card face down, its exiler free to go on looking at it (CR 406.3); the rest go where
     * the look puts them ({@code LookAtTopCardsEffect}).
     */
    EXILE_FACE_DOWN,
    TOP_OF_LIBRARY,
    GRAVEYARD,
    /** Put the chosen card (an Aura) onto the battlefield attached to a specific permanent named by
     *  {@link LibrarySearchParams#attachToPermanentId()} (Sovereigns of Lost Alara). */
    BATTLEFIELD_ATTACHED_TO_PERMANENT,
    CAST_WITHOUT_PAYING,
    /** Discover a qualifying card: cast it for free or put it into its controller's hand. */
    DISCOVER,
    /** Cast one eligible card from a held-out pile for free, then put every other card into hand. */
    CAST_ONE_AND_PUT_REST_INTO_HAND,
    /** Exile one chosen card, then offer it for casting without paying its mana cost. */
    EXILE_AND_MAY_CAST_WITHOUT_PAYING,
    /** Exile one chosen card face down and offer an eligible card for a free cast or its owner's hand. */
    EXILE_FACE_DOWN_AND_MAY_CAST_OR_PUT_INTO_HAND,
    /** Put the chosen card onto the battlefield under the searching player's control (Bribery). */
    BATTLEFIELD_UNDER_SEARCHER
}
