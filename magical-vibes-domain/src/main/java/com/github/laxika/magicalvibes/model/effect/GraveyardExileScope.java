package com.github.laxika.magicalvibes.model.effect;

/**
 * Scope selector for {@link ExileCardsEffect}: which graveyard(s) are affected, or that a card subject names the cards.
 */
public enum GraveyardExileScope {

    /** A player exiles {@code count} cards from their OWN graveyard (choosing when they have more). */
    OWN,

    /**
     * "That player exiles {@code count} cards from their graveyard": the player the trigger event was about, the stack
     * entry's non-targeting {@code targetId} (the enchanted player whose upkeep it is, Curse of Oblivion), choosing
     * when they have more.
     */
    TRIGGERING_PLAYER,

    /**
     * Exiles ALL cards matching the filter from the controller's OWN graveyard (Zombie Mob).
     * A {@code null} filter exiles the whole graveyard. {@code count} is unused.
     */
    OWN_ALL_MATCHING,

    /** Exiles the ENTIRE graveyard of a TARGET player. */
    TARGET_PLAYER_ENTIRE,

    /** Exiles the entire graveyard of the dying creature's last controller, the triggering permanent's controller. */
    DYING_CREATURE_CONTROLLER,

    /**
     * Exiles ALL cards matching the filter from a TARGET player's graveyard (Crypt Incursion).
     * A {@code null} filter exiles the whole graveyard. {@code count} is unused; the number of
     * cards exiled this way lands on the entry's event value for a following {@code EventValue}
     * reader.
     */
    TARGET_PLAYER_ALL_MATCHING,

    /** Exiles all cards from EVERY player's graveyard. */
    ALL_PLAYERS,

    /** Exiles all cards from every OPPONENT's graveyard. */
    ALL_OPPONENTS,

    /**
     * Each opponent keeps {@code count} cards of their choice in their graveyard and exiles the rest
     * (Watchers of the Dead). An opponent with {@code count} or fewer cards keeps them all.
     */
    EACH_OPPONENT_KEEP,

    /**
     * Exiles the cards the effect's card subject names in a graveyard, a library or a hand ("exile it from your
     * graveyard" after an earlier step put it there, "exile target card from a graveyard"). {@code count} is unused.
     */
    CARDS
}
