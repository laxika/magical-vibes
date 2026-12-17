package com.github.laxika.magicalvibes.model;

/**
 * Which face of a card a spell is cast as, for an effect that lets a player cast a card with certain characteristics:
 * only the characteristics of the face being cast are evaluated (CR 716.3a for an Adventure, CR 712.8b for a modal
 * double-faced card's face, chosen before the card is put onto the stack; CR 709.3, 709.3a for a split card's half).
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
    SECOND_HALF
}
