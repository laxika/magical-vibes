package com.github.laxika.magicalvibes.model;

/**
 * Where a card an effect lets its controller cast while it resolves goes when it isn't cast
 * ({@link GameData.ResolutionCastFollowUp#notCastDestination}).
 */
public enum IfNotCast {
    /** The bottom of its owner's library. */
    LIBRARY_BOTTOM,
    /** The top of its owner's library. */
    LIBRARY_TOP,
    /** Its owner's library, at a random position (it is shuffled in). */
    LIBRARY_SHUFFLED_IN,
    /** The library where it still is, for the effect's next steps to put away. */
    STAYS_IN_LIBRARY,
    /** Exile, where it still is. */
    STAYS_EXILED,
    /** Its owner's hand. */
    HAND,
    /** Its owner's graveyard, where it still is. */
    STAYS_IN_GRAVEYARD,
    /** Its owner's graveyard, from exile (madness, CR 702.35a) or a library. */
    GRAVEYARD,
    /** Exile, from its owner's library (the top card an offer looked at). */
    EXILED,
    /** Outside the game, where it still is. */
    STAYS_OUTSIDE_GAME,
    /** The command zone, where it still is. */
    STAYS_IN_COMMAND_ZONE
}
