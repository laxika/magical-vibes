package com.github.laxika.magicalvibes.model;

/**
 * Why counters are put, for the replacement effects that care: "if an effect would put one or more counters" replaces
 * only the counters an effect puts (CR 614.16, 609.1), "if a modular triggered ability would put" only modular's.
 */
public enum CounterCause {
    /** The effect of a resolving spell or ability, or a replacement effect, also for counters a permanent enters with. */
    EFFECT,
    /** The effect of a modular triggered ability (CR 702.43a). */
    MODULAR_ABILITY,
    /** The payment of a cost, a loyalty ability's included (CR 606.4). */
    COST,
    /** The results of combat damage, which a rule rather than an effect deals (CR 120.3, 510.2). */
    COMBAT_DAMAGE,
    /** A turn-based action, such as a Saga's lore counter (CR 505.4). */
    TURN_BASED_ACTION;

    public boolean isEffect() {
        return this == EFFECT || this == MODULAR_ABILITY;
    }
}
