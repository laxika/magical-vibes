package com.github.laxika.magicalvibes.model;

/**
 * The state of an exile free cast that paused to offer the spell's kicker cost, or to ask for the mana of its cost
 * increase, so the cast resumes with the same options once the controller answers.
 *
 * @param baseGenericCost the generic mana the spell is cast for rather than its mana cost ("by paying {2}",
 *                        CR 118.9); 0 for a cast without paying its mana cost
 */
public record FreeCastKickerOffer(boolean grantHaste, boolean returnToHandIfUnable, boolean suspendHaste,
                                  boolean completeInput, int face, int baseGenericCost) {

    public FreeCastKickerOffer(boolean grantHaste, boolean returnToHandIfUnable, boolean suspendHaste,
                               boolean completeInput, int face) {
        this(grantHaste, returnToHandIfUnable, suspendHaste, completeInput, face, 0);
    }
}
