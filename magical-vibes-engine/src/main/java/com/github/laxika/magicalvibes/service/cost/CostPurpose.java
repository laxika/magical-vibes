package com.github.laxika.magicalvibes.service.cost;

/**
 * What a cost is paid for. It decides how the payment's log line ends and which prohibitions apply ("can't pay life to
 * cast spells or activate abilities" says nothing of a special action); the payment itself (the zone moves, their
 * events and replacements) is the same for every purpose, since a cost is never an effect (Library of Leng's "if an
 * effect causes you to discard" applies to none of them).
 */
public enum CostPurpose {

    /** An additional or alternative cost of a spell being cast (CR 601.2f, 601.2h). */
    SPELL_CAST,

    /** A cost of an activated ability being activated (CR 602.2b, 601.2h). */
    ACTIVATION,
    /** A cost of turning a face-down permanent face up, a special action (CR 116.2b, 702.37e). */
    SPECIAL_ACTION,

    /** A cost a resolving spell or ability asks for ("unless", "if you do", CR 118.12). */
    RESOLUTION
}
