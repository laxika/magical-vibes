package com.github.laxika.magicalvibes.model.amount;

/**
 * The total damage actually dealt to the targeted permanent this turn. Prevented damage is not
 * included, and the total survives effects that remove damage marked on the permanent, such as
 * regeneration.
 *
 * @param excessOnly whether only the excess damage counts (CR 120.10)
 */
public record DamageDealtToTargetPermanentThisTurn(boolean excessOnly) implements DynamicAmount {

    /** All of the damage. */
    public DamageDealtToTargetPermanentThisTurn() {
        this(false);
    }

    /** "That excess damage" of "if that creature was dealt excess damage this turn". */
    public static DamageDealtToTargetPermanentThisTurn excess() {
        return new DamageDealtToTargetPermanentThisTurn(true);
    }
}
