package com.github.laxika.magicalvibes.model;

/**
 * A choice a spell's caster announces as it is cast (CR 601.2b, 601.2c), in the order the cast asks for it. A cast
 * whose {@link CastRequest} leaves a step open ({@link CastRequest#openSteps}) has the engine ask its caster for it
 * ({@code CastAnnouncer}), as the client and the AI do; a cast that announces every choice up front, as
 * a test's may, leaves none open and is asked nothing.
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
     * Whether its buyback cost is paid (CR 601.2b, 702.27a), offered only when that cost could be paid beside the rest
     * of the cast; the objects a paid buyback sacrifices or discards are named by {@link #COSTS}.
     */
    BUYBACK,
    /**
     * How many times it pays each of its additional costs that may be paid any number of times, or once each (a
     * multikicker, replicate, "[A] and/or [B]" kicker or offspring: CR 601.2b, 702.33c, 702.56a).
     */
    REPEATS,
    /** The value of the X in its cost (CR 601.2b, 107.3). */
    X,
    /**
     * How many of the Phyrexian mana symbols of the mana cost it pays are paid with 2 life each rather than with mana
     * (CR 601.2b, 107.4f), at most as many as its caster's life allows (CR 119.4); asked only when the cast pays that
     * mana cost.
     */
    PHYREXIAN,
    /**
     * Its targets (CR 601.2c), and before them the creature type it chooses as it is cast, when its targets must have
     * that type ("target creatures of the creature type of your choice").
     */
    TARGETS,
    /**
     * The objects each of its costs takes that the cast still has to name, its additional costs, its permission's and
     * those of the alternative cost it pays: the permanents it sacrifices, taps, returns, exiles or puts counters on,
     * the graveyard cards it exiles or collects as evidence, the hand cards it discards, exiles or reveals, a forage's
     * Food or cards, and the cards each payment of a repeatable cost takes, one cost at a time in the order of its
     * costs (CR 601.2b, 601.2h); last what it gives up to reduce its cost. Declining an optional cost, or taking none
     * for a cost of "any number", is one of its answers.
     */
    COSTS,
    /** The card it reveals from its caster's hand for an additional cost, or, for an optional one, none (CR 601.2b). */
    REVEAL,
    /**
     * The cards it exiles from its caster's graveyard for delve, each paying for one generic mana of its total cost
     * (CR 702.66a, 702.66b).
     */
    DELVE,
    /**
     * The untapped permanents its caster taps to help pay, once its total cost is known (CR 702.51b, 702.126b):
     * creatures for convoke, each paying for a colored mana of its color or a generic mana (CR 702.51a), and artifacts
     * for improvise, each paying for a generic mana (CR 702.126a).
     */
    CONVOKE,
    /**
     * Which other player, if any, helps pay its assist cost, then how much of that cost's generic mana that player
     * pays, who may activate mana abilities before answering (CR 702.132a). The second question is asked of the player
     * chosen, not of the caster ({@link CastRequest#assist()}). A cast that left this step closed is asked it only when
     * its caster's mana can't pay.
     */
    ASSIST,
    /**
     * Its payment, asked only when the mana its caster has can't pay its total cost but their mana abilities could
     * add more: they activate them, then pay or don't cast it (CR 601.2g, 601.2h, 605.3a).
     */
    PAYMENT
}
