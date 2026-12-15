package com.github.laxika.magicalvibes.model;

/**
 * When a unit of mana leaves its player's mana pool if it is still unspent. A mana pool empties at
 * the end of each step and phase (CR 106.4); effects such as "until end of turn" or "until end of
 * combat" make mana last longer. Constants are ordered from the shortest-lived to the longest-lived.
 */
public enum ManaExpiry {

    /** Empties at the end of the current step or phase (CR 106.4). */
    STEP,

    /** Survives step and phase ends until the current combat ends. */
    END_OF_COMBAT,

    /** Survives step and phase ends until the end of the turn. */
    END_OF_TURN
}
