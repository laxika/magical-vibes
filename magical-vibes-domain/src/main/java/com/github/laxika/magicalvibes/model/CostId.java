package com.github.laxika.magicalvibes.model;

import static com.github.laxika.magicalvibes.model.CostId.Takes.ANY;
import static com.github.laxika.magicalvibes.model.CostId.Takes.NONE;
import static com.github.laxika.magicalvibes.model.CostId.Takes.ONE;

/**
 * Which cost of a cast a {@link CostPayment} pays: each names the objects one cost, or one of the costs an
 * "[A] or [B]" choice offers, takes when the cast is announced (CR 601.2b). A request names each at most once. The
 * wire request uses the same ids, and the cast route reading it decides which cost of its own each pays.
 *
 * <p>Each id says how many permanents, hand cards and graveyard cards its payment may name ({@link Takes}), as the
 * routes reading it pay them, and {@link CostPayment} refuses a payment that doesn't fit: a cost that takes one object
 * reads that one, so a second would go unpaid instead of being refused.
 */
public enum CostId {

    /** The one permanent an additional or alternative cost sacrifices, a blight's creature or a forage's Food. */
    SACRIFICE(ONE, NONE, NONE),

    /**
     * The permanents an alternative cost sacrifices, taps or returns. Named with none, a wire request asks for a
     * plot or warp cast of a hand card that has that keyword.
     */
    ALTERNATIVE_COST(ANY, NONE, NONE),

    /**
     * The graveyard cards a cost exiles (escape, delve-like costs, collect evidence, a forage). Named with none, a
     * cast from a graveyard says it exiles none, which isn't the same as naming nothing.
     */
    GRAVEYARD_EXILE(NONE, NONE, ANY),

    /** The one hand card a "discard a card" cost, or the discard alternative of an "[A] or [B]" cost, discards. */
    DISCARD(NONE, ONE, NONE),

    /** The hand cards a cost that discards or exiles several cards from hand takes. */
    DISCARDS(NONE, ANY, NONE),

    /** The permanents a sacrifice tax a permanent on the battlefield imposes on the spell sacrifices. */
    IMPOSED_SACRIFICE(ANY, NONE, NONE),

    /** The permanents an optional or repeatable additional cost sacrifices, taps or returns, or a waterbend taps. */
    ADDITIONAL_COST_SACRIFICE(ANY, NONE, NONE),

    /** The one hand card an alternative cost discards. */
    ALTERNATIVE_COST_DISCARD(NONE, ONE, NONE),

    /** The one permanent or hand card a behold cost names: one object in all, never one of each. */
    BEHOLD(ONE, ONE, NONE, true),

    /** The permanents and hand cards a behold cost choosing among several names. */
    BEHOLD_SELECTION(ANY, ANY, NONE),

    /** The creatures the casualty costs of the spell sacrifice, one per instance (CR 702.153a). */
    CASUALTY(ANY, NONE, NONE),

    /** The creatures a conspire cost taps (CR 702.78a). */
    CONSPIRE(ANY, NONE, NONE),

    /** The hand cards spliced onto the spell, and the permanents their splice costs name (CR 702.47a). */
    SPLICE(ANY, ANY, NONE),

    /** The permanents a cost of a cast from a graveyard taps. */
    TAP(ANY, NONE, NONE),

    /** The one hand card a retrace cast discards. */
    RETRACE_DISCARD(NONE, ONE, NONE),

    /** The permanents a cast from exile or from the top of a library removes counters from to pay its cost. */
    COUNTER_REMOVAL(ANY, NONE, NONE),

    /**
     * The permanents the additional cost of the permission a spell is cast through sacrifices: a permission to cast
     * the top card of a library for an additional sacrifice (Into the Pit).
     */
    PERMISSION_SACRIFICE(ANY, NONE, NONE),

    /**
     * The cards the costs of the permission a spell is cast from a graveyard through take: the hand cards a flashback
     * cost discards and the cards it exiles from its caster's graveyard, counted as that graveyard is once the spell's
     * card has left it.
     */
    PERMISSION_CARDS(NONE, ANY, ANY),

    /**
     * The objects a kicker's costs use on a cast from a graveyard, from exile or from the top of a library: the
     * permanents it sacrifices, taps or returns, the one hand card it discards and the graveyard cards a forage exiles.
     */
    KICKER(ANY, ONE, ANY),

    /**
     * The objects the payments of a repeatable cost use (squad's discards and exiles) on a cast from a graveyard, from
     * exile or from the top of a library: hand and graveyard cards, never permanents.
     */
    REPEATED_COST(NONE, ANY, ANY);

    /** How many objects of one kind a cost's payment may name. */
    public enum Takes {

        /** None: the cost takes no object of this kind. */
        NONE,

        /** At most one. */
        ONE,

        /** Any number. */
        ANY;

        /** Whether a payment naming {@code count} objects of this kind fits. */
        public boolean allows(int count) {
            return switch (this) {
                case NONE -> count == 0;
                case ONE -> count <= 1;
                case ANY -> true;
            };
        }
    }

    private final Takes permanents;
    private final Takes handCards;
    private final Takes graveyardCards;
    private final boolean oneObjectInAll;

    CostId(Takes permanents, Takes handCards, Takes graveyardCards) {
        this(permanents, handCards, graveyardCards, false);
    }

    CostId(Takes permanents, Takes handCards, Takes graveyardCards, boolean oneObjectInAll) {
        this.permanents = permanents;
        this.handCards = handCards;
        this.graveyardCards = graveyardCards;
        this.oneObjectInAll = oneObjectInAll;
    }

    /** How many permanents a payment of this cost may name. */
    public Takes permanents() {
        return permanents;
    }

    /** How many hand cards a payment of this cost may name. */
    public Takes handCards() {
        return handCards;
    }

    /** How many graveyard cards a payment of this cost may name. */
    public Takes graveyardCards() {
        return graveyardCards;
    }

    /** Whether a payment of this cost names at most one object across its slots ({@link #BEHOLD}). */
    public boolean oneObjectInAll() {
        return oneObjectInAll;
    }
}
