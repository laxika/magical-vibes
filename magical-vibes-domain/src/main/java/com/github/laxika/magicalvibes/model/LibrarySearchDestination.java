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
    BATTLEFIELD,
    BATTLEFIELD_TAPPED,
    EXILE_IMPRINT,
    EXILE,
    /** The cards are exiled "with" the source permanent of the effect ({@code SeekLibraryEffect}, {@code SearchLibraryEffect}). */
    EXILE_WITH_SOURCE,
    /** Exile any number of matching cards and grant permission to cast each until end of turn. */
    EXILE_PLAYABLE_ANY_NUMBER,
    /** Exile one card face down with a source while returning a preselected remainder to the bottom randomly. */
    EXILE_ONE_FACE_DOWN_REST_TO_BOTTOM_RANDOM,
    /** Exile two cards face down with a source while returning a preselected remainder to the bottom randomly. */
    EXILE_TWO_FACE_DOWN_REST_TO_BOTTOM_RANDOM,
    /** Exile one card face down with a source while putting a preselected remainder on the bottom in any order. */
    EXILE_ONE_FACE_DOWN_REST_TO_BOTTOM,
    /**
     * Exile the chosen looked-at card face down, its exiler free to go on looking at it (CR 406.3), as the parked
     * entry's {@code StepKind.EXILE} step; the rest go where the look puts them ({@code LookAtTopCardsEffect}).
     */
    EXILE_FACE_DOWN,
    /** Exile one card face down with a source while putting a preselected remainder into the target player's graveyard. */
    EXILE_ONE_FACE_DOWN_REST_TO_GRAVEYARD,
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
    /** Hold selected cards out of every zone until the bounded-pick follow-up completes. */
    HOLD_OUT,
    /**
     * Hold each chosen card out of every zone, a pick being mandatory only while nothing has been
     * chosen yet ("choose a creature card and/or a land card"), then put the held cards into hand.
     */
    HOLD_OUT_THEN_HAND,
    /** As {@link #HOLD_OUT_THEN_HAND}, but the controller then picks battlefield or hand for all held cards. */
    HOLD_OUT_THEN_BATTLEFIELD_OR_HAND,
    /** Put one selected held-out card onto the battlefield and the rest into hand. */
    BATTLEFIELD_ONE_AND_PUT_REST_INTO_HAND,
    /** Exile one chosen card, then offer it for casting without paying its mana cost. */
    EXILE_AND_MAY_CAST_WITHOUT_PAYING,
    /** Exile one chosen card face down and offer an eligible card for a free cast or its owner's hand. */
    EXILE_FACE_DOWN_AND_MAY_CAST_OR_PUT_INTO_HAND,
    /** Exile the chosen card face up and hold it for a later free cast, then continue the
    *  {@code PendingEachPlayerLibraryExile} queue (Jace, Architect of Thought's −8). */
    EXILE_FOR_FREE_CAST,
    /** Put the chosen card onto the battlefield under the searching player's control (Bribery). */
    BATTLEFIELD_UNDER_SEARCHER,
    /** Gifts Ungiven — the chosen cards are held out of every zone until an opponent has chosen
     *  which two of them go to the graveyard; the rest then go to the searcher's hand. The pool is
     *  carried in {@link LibrarySearchParams#found()} and handed to the opponent as a
     *  {@link PendingPileSeparation} with {@link CardPileDisposition#GIFTS_UNGIVEN}. */
    GIFTS_UNGIVEN_POOL,
    /** Threats Undetected — the revealed cards are held out until an opponent chooses two to
     * shuffle back into the controller's library and the rest go to hand. */
    THREATS_UNDETECTED_POOL,
    /** Signal the Clans — the revealed creature cards are held out of every zone in
     *  {@link LibrarySearchParams#found()} until the search ends. If exactly three cards
     *  with different names were revealed, one of them is chosen at random and put into the
     *  searcher's hand; every other revealed card is shuffled back into the library. */
    SIGNAL_THE_CLANS_POOL
}
