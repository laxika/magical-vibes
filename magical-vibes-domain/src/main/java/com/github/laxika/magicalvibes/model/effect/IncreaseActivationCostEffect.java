package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;

/**
 * Increases an activated ability's generic mana cost by a dynamically evaluated amount.
 *
 * @param definesX the amount is the value the ability's text gives an {X} printed in its activation cost ("{X}, {T}:
 *                 Draw a card. X is the number of cards in an opponent's hand", CR 107.3c), which the mana cost leaves
 *                 out ({@code {0}}) because the player chooses no value for it; the activation cost still contains {X}
 */
public record IncreaseActivationCostEffect(DynamicAmount amount, boolean definesX)
        implements ActivationCostModifierEffect {

    /** "This ability costs {1} more to activate for each ..." */
    public IncreaseActivationCostEffect(DynamicAmount amount) {
        this(amount, false);
    }

    /** The {X} in the activation cost is {@code amount}, as the ability's text says. */
    public static IncreaseActivationCostEffect definingX(DynamicAmount amount) {
        return new IncreaseActivationCostEffect(amount, true);
    }

    @Override
    public boolean reducesGenericCost() {
        return false;
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.NOT_FOR_SPELLS;
    }
}
