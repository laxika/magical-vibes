package com.github.laxika.magicalvibes.model;

/**
 * A choice a spell's caster announces as it is cast (CR 601.2b, 601.2c), in the order the cast asks for it. A cast
 * whose {@link CastRequest} leaves a step open ({@link CastRequest#openSteps}) has the engine ask its caster for it
 * ({@code CastAnnouncer}); a cast that announces every choice up front, as a client's, the AI's or a test's does,
 * leaves none open and is asked nothing.
 */
public enum CastStep {
    /**
     * Which face of the card is cast: the card, its Adventure (CR 716.3) or a modal double-faced card's back face,
     * chosen before the card is put onto the stack (CR 712.8b).
     */
    FACE,
    /** The modes of a modal spell (CR 601.2b, 700.2). */
    MODES,
    /**
     * The side of each "[A] or [B]" additional cost it pays (CR 601.2b), asked when more than one could be paid and
     * announced alone when only one could.
     */
    COST_WAY,
    /** Whether its kicker is paid (CR 601.2b, 702.33). */
    KICKER,
    /**
     * How many times it pays each of its additional costs that may be paid any number of times, or once each (a
     * multikicker, replicate, "[A] and/or [B]" kicker or offspring: CR 601.2b, 702.33c, 702.56a).
     */
    REPEATS,
    /** The value of the X in its cost (CR 601.2b, 107.3). */
    X,
    /** Its targets (CR 601.2c). */
    TARGETS,
    /** The card it reveals from its caster's hand for an additional cost, or, for an optional one, none (CR 601.2b). */
    REVEAL,
    /**
     * The cards it exiles from its caster's graveyard for delve, each paying for one generic mana of its total cost
     * (CR 702.66a, 702.66b).
     */
    DELVE,
    /**
     * Its payment, asked only when the mana its caster has can't pay its total cost but their mana abilities could
     * add more: they activate them, then pay or don't cast it (CR 601.2g, 601.2h, 605.3a).
     */
    PAYMENT
}
