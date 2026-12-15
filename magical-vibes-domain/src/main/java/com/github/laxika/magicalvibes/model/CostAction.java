package com.github.laxika.magicalvibes.model;

/**
 * What a cost of a cast does with the objects its payment names, published with each cost a cast may pay under its
 * {@link CostKey}, so a client picks the cost it collects objects for by what it does, never by its label. A side of an
 * "[A] or [B]" cost that takes no object ({@link #PAY_LIFE}, {@link #PAY_MANA}) is listed too: a payment keyed to it
 * names nothing and announces that side (CR 601.2b).
 */
public enum CostAction {

    /** Sacrifices permanents. */
    SACRIFICE,

    /** Exiles a permanent. */
    EXILE_PERMANENT,

    /** Taps untapped permanents (a flashback's tap, harmonize's creature). */
    TAP,

    /** Returns permanents to their owner's hand. */
    RETURN_TO_HAND,

    /** Removes counters from permanents. */
    REMOVE_COUNTERS,

    /** Puts counters on a permanent (a blight). */
    PUT_COUNTERS,

    /** Discards hand cards. */
    DISCARD,

    /** Exiles cards from its caster's hand (a pitch cost such as Force of Will's). */
    EXILE_FROM_HAND,

    /** Reveals a card from its caster's hand, which stays there. */
    REVEAL,

    /** Exiles cards from its caster's graveyard (escape, a flashback's exiles). */
    EXILE_FROM_GRAVEYARD,

    /**
     * Beholds: names a permanent its caster controls or reveals a card from its caster's hand, of the kind the cost
     * asks for (CR 701.4a).
     */
    BEHOLD,

    /** Forages: sacrifices a Food or exiles three cards from its caster's graveyard (CR 701.61a). */
    FORAGE,

    /** Pays life: the life side of an "[A] or [B]" cost, which takes no object. */
    PAY_LIFE,

    /** Pays mana with the spell's mana cost: the mana side of an "[A] or [B]" cost, which takes no object. */
    PAY_MANA
}
