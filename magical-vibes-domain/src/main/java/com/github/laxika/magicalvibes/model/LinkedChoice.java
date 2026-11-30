package com.github.laxika.magicalvibes.model;

/**
 * The pair of linked abilities a permanent's recorded choice belongs to (CR 607.1): the ability that refers to "the
 * chosen creature" reads only what its own linked ability recorded, never a choice of another pair on the same object.
 * A permanent keeps each choice under its pair and the copy effect supplying its abilities
 * ({@link Card#getCopyScopeId()}), so a permanent that becomes a copy reads only choices its copied abilities made
 * (CR 707.7); see {@link Permanent#getLinkedChoice(LinkedChoice)}.
 */
public enum LinkedChoice {
    /**
     * "Choose a [permanent]" and "the chosen [permanent]" (CR 607.2d): Dauntless Bodyguard, Tyrannical Pitlord, Scheming
     * Fence, Zenos yae Galvus.
     */
    CHOSEN_PERMANENT,
    /**
     * An ability that puts a creature onto the battlefield and one that refers to "the creature put onto the
     * battlefield with" this object (CR 607.2c): Diabolic Servitude, Havengul Mystery.
     */
    PUT_ONTO_BATTLEFIELD,
    /**
     * The permanent whose ability created this token ({@code CreateTokenAndLinkToSourceEffect}), which a token linked
     * to it refers to in "when this leaves the battlefield, sacrifice [that permanent]".
     */
    CREATOR,
    /**
     * The card exiled by the ability that created this token and gave it "when this leaves the battlefield, return the
     * exiled card to its owner's graveyard" (Hofri Ghostforge's Spirits): a card id. A copy of the token has the
     * ability but no such card (Hofri Ghostforge's rulings).
     */
    EXILED_CARD,
    /**
     * "Choose a creature card exiled with this" and "this has all abilities of the last chosen card" (Koh, the Face
     * Stealer): a card id.
     */
    CHOSEN_EXILED_CARD
}
