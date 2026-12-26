package com.github.laxika.magicalvibes.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Which face of a card a spell is cast as, for an effect that lets a player cast a card with certain characteristics:
 * only the characteristics of the face being cast are evaluated (CR 716.3a for an Adventure, CR 712.8b for a modal
 * double-faced card's face, chosen before the card is put onto the stack; CR 709.3, 709.3a for a split card's half; CR 719.3a for a prototyped spell).
 */
public enum SpellFace {
    /**
     * The card itself: its front face, or the only face of a single-faced card. A split card cast as the card casts
     * both halves, a fused split spell with the halves' combined characteristics (CR 702.102a, 702.102b).
     */
    CARD,
    /** An adventurer card's Adventure. */
    ADVENTURE,
    /** A modal double-faced card's back face. */
    BACK_FACE,
    /** A split card's first half. */
    FIRST_HALF,
    /** A split card's second half. */
    SECOND_HALF,
    /** A card with prototype cast prototyped, with its prototype mana cost, color, power and toughness (CR 719.3a). */
    PROTOTYPED,
    /**
     * A transforming double-faced card's back face, the card cast transformed and put onto the stack with that face up
     * (CR 712.8a): a defeated Siege's "you may cast it transformed" (CR 310.12b). Only an effect that names it casts a
     * card this way, so it is never among {@link #CASTABLE}.
     */
    TRANSFORMED,
    /** A card with morph or disguise cast face down, which a cast its player begins names and is never asked (CR 702.37c). */
    FACE_DOWN,
    /**
     * A creature card cast from its caster's hand as though it were the card a static effect names (The Colossal
     * Dreadmaw), with that card's characteristics from the moment it is put on the stack (CR 601.2a). Only a cast its
     * player begins is offered it, so it is never among {@link #CASTABLE}.
     */
    NAMED_CARD;

    /** The faces a card may be cast as when an effect doesn't name {@link #TRANSFORMED}. */
    public static final Set<SpellFace> CASTABLE = Collections.unmodifiableSet(EnumSet.range(CARD, PROTOTYPED));
}
