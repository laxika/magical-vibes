package com.github.laxika.magicalvibes.model;

/**
 * Something about the source that produced a unit of mana that later effects ask about, such as
 * "if {S} was spent" or "spend only mana produced by creatures". A unit keeps its traits however its
 * color or expiry later changes.
 */
public enum ManaSourceTrait {

    /** Produced by a snow source; pays {S} costs. */
    SNOW,

    /** Produced by a Cave. */
    CAVE,

    /** Produced by a Desert. */
    DESERT,

    /** Produced by a Treasure. */
    TREASURE,

    /** Produced by an artifact other than a Treasure (a Treasure's mana carries {@link #TREASURE} instead). */
    ARTIFACT,

    /** Produced by a basic land. */
    BASIC_LAND,

    /** Produced by a source that could produce two or more colors of mana. */
    MULTICOLORED,

    /** Produced by a legendary source. */
    LEGENDARY,

    /** Produced by a creature. */
    CREATURE,

    /** Produced by an ability that caused its controller to lose life. */
    LIFE_LOSS_ABILITY
}
