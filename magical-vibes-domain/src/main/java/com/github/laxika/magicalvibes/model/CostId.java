package com.github.laxika.magicalvibes.model;

import static com.github.laxika.magicalvibes.model.Takes.ANY;
import static com.github.laxika.magicalvibes.model.Takes.NONE;

/**
 * Which cost of a cast a {@link CostPayment} pays: each names the objects one cost takes when the cast is announced
 * (CR 601.2b). A request names each at most once. The wire request uses the same ids, and the cast route reading it
 * decides which cost of its own each pays.
 *
 * <p>Each id says how many permanents, hand cards and graveyard cards its payment may name ({@link Takes}), as the
 * routes reading it pay them, and {@link CostPayment} refuses a payment that doesn't fit.
 *
 * <p>The ids give way to {@link CostKey}s, which name one cost of the cast each ({@link CostRef}).
 */
public enum CostId implements CostRef {

    /** The permanents a sacrifice tax a permanent on the battlefield imposes on the spell sacrifices. */
    IMPOSED_SACRIFICE(ANY, NONE, NONE),

    /** The creatures the casualty costs of the spell sacrifice, one per instance (CR 702.153a). */
    CASUALTY(ANY, NONE, NONE),

    /** The creatures a conspire cost taps (CR 702.78a). */
    CONSPIRE(ANY, NONE, NONE),

    /** The hand cards spliced onto the spell, and the permanents their splice costs name (CR 702.47a). */
    SPLICE(ANY, ANY, NONE);

    private final Takes permanents;
    private final Takes handCards;
    private final Takes graveyardCards;

    CostId(Takes permanents, Takes handCards, Takes graveyardCards) {
        this.permanents = permanents;
        this.handCards = handCards;
        this.graveyardCards = graveyardCards;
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
}
