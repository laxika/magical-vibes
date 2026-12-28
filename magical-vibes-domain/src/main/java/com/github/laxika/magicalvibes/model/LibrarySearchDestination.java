package com.github.laxika.magicalvibes.model;

public enum LibrarySearchDestination {
    HAND,
    /** The found cards are revealed and stay in the library, which is then shuffled ({@code SearchLibraryEffect}). */
    REVEAL_ONLY,
    /**
     * The found cards stay in the library, for later steps of the resolution to move: a search whose own text does
     * nothing more with them, neither reveal nor move nor shuffle.
     */
    KEEP_IN_LIBRARY,
    BATTLEFIELD,
    BATTLEFIELD_TAPPED,
    EXILE_IMPRINT,
    EXILE,
    /** The cards are exiled "with" the source permanent of the effect ({@code SeekLibraryEffect}, {@code SearchLibraryEffect}). */
    EXILE_WITH_SOURCE,
    /**
     * Exile the chosen looked-at card face down, its exiler free to go on looking at it (CR 406.3); the rest go where
     * the look puts them ({@code LookAtTopCardsEffect}).
     */
    EXILE_FACE_DOWN,
    TOP_OF_LIBRARY,
    GRAVEYARD,
    /** Put the chosen card onto the battlefield under the searching player's control (Bribery). */
    BATTLEFIELD_UNDER_SEARCHER
}
