package com.github.laxika.magicalvibes.model;

/**
 * Which cost of a cast a {@link CostPayment} pays: each names the objects one cost, or one of the costs an
 * "[A] or [B]" choice offers, takes when the cast is announced (CR 601.2b). A request names each at most once. The
 * wire request uses the same ids, and the cast route reading it decides which cost of its own each pays.
 */
public enum CostId {

    /** The one permanent an additional or alternative cost sacrifices, a blight's creature or a forage's Food. */
    SACRIFICE,

    /**
     * The permanents an alternative cost sacrifices, taps or returns. Named with none, a wire request asks for a
     * plot or warp cast of a hand card that has that keyword.
     */
    ALTERNATIVE_COST,

    /**
     * The graveyard cards a cost exiles (escape, delve-like costs, collect evidence, a forage). Named with none, a
     * cast from a graveyard says it exiles none, which isn't the same as naming nothing.
     */
    GRAVEYARD_EXILE,

    /** The one hand card a "discard a card" cost, or the discard alternative of an "[A] or [B]" cost, discards. */
    DISCARD,

    /** The hand cards a cost that discards or exiles several cards from hand takes. */
    DISCARDS,

    /** The permanents a sacrifice tax a permanent on the battlefield imposes on the spell sacrifices. */
    IMPOSED_SACRIFICE,

    /** The permanents an optional or repeatable additional cost sacrifices, taps or returns, or a waterbend taps. */
    ADDITIONAL_COST_SACRIFICE,

    /** The one hand card an alternative cost discards. */
    ALTERNATIVE_COST_DISCARD,

    /** The one permanent or hand card a behold cost names. */
    BEHOLD,

    /** The permanents and hand cards a behold cost choosing among several names. */
    BEHOLD_SELECTION,

    /** The creature a casualty cost sacrifices (CR 702.153a). */
    CASUALTY,

    /** The creatures a conspire cost taps (CR 702.78a). */
    CONSPIRE,

    /** The hand cards spliced onto the spell, and the permanents their splice costs name (CR 702.47a). */
    SPLICE,

    /** The permanents a cost of a cast from a graveyard taps. */
    TAP,

    /** The hand card a retrace cast discards. */
    RETRACE_DISCARD,

    /** The permanents a cast from exile or from the top of a library removes counters from to pay its cost. */
    COUNTER_REMOVAL,

    /** The objects a kicker's costs use on a cast from a graveyard, from exile or from the top of a library. */
    KICKER,

    /**
     * The objects the payments of a repeatable cost use (squad's discards and exiles) on a cast from a graveyard, from
     * exile or from the top of a library.
     */
    REPEATED_COST
}
