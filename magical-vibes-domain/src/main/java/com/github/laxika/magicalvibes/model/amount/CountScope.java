package com.github.laxika.magicalvibes.model.amount;

/** Whose game objects a counting amount looks at, relative to the effect's controller. */
public enum CountScope {
    CONTROLLER,
    OPPONENTS,
    ANY_PLAYER,
    /** The player remembered by the source permanent's as-enters choice. */
    CHOSEN_PLAYER,
    /**
     * The single player targeted by the effect (read from the stack entry's target channel via
     * {@code AmountContext.targetPermanentId} — which, for player-targeting effects, holds the
     * target player's id), or the controller of the targeted permanent or spell; a permanent an earlier step of
     * the resolution removed is read by its last-known controller ("you gain 1 life for each creature card
     * in its controller's hand" after "destroy target creature", Impose Hierarchy). Evaluates to
     * nothing when there is no target.
     */
    TARGET_PLAYER,
    /**
     * Every player the effect targets ("creatures target players control", "creatures those opponents
     * control"): the stack entry's player targets, a target that has become illegal left out (CR 608.2b).
     */
    TARGET_PLAYERS,
    /**
     * The player being attacked by the effect's source permanent (the source's attack target if it
     * is a player, otherwise the controller of the attacked planeswalker). Evaluates to nothing when
     * the source is not attacking. Used by combat characteristic-defining abilities that count what
     * "defending player controls" (Gaea's Liege).
     */
    DEFENDING_PLAYER,
    /**
     * The controller of the permanent the source Aura/Equipment is attached to ("its controller").
     * Distinct from {@link #CONTROLLER}, which is the Aura/Equipment's own controller (CR 109.5
     * "you"). Evaluates to nothing when the source is unattached. Used by Righteous Authority
     * ("+1/+1 for each card in its controller's hand").
     */
    ATTACHED_CONTROLLER,
    /**
     * The player whose turn it is ("that opponent" of an "on each opponent's turn" trigger: "the number of cards in
     * their hand", Champions of Minas Tirith).
     */
    ACTIVE_PLAYER,
    /**
     * The controller of the permanent the amount is read against ({@code AmountContext.sourcePermanent}): for an amount
     * read once for each permanent of a set, that permanent's controller ("each creature your opponents control gets
     * -1/-1 for each poison counter its controller has", Phyresis Outbreak; "damage to each creature that player
     * controls equal to the number of creatures they control", Incite Rebellion), else the effect's source's
     * controller. Evaluates to nothing without that permanent.
     */
    SOURCE_CONTROLLER,
    /**
     * The player facing the villainous choice being performed ("the number of cards in their hand" in its option,
     * Sycorax Commander): the stack entry's {@code facingPlayerId}, read by {@code Subjects.facingPlayer()} too.
     * Evaluates to nothing without one.
     */
    FACING_PLAYER
}
