package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.amount.Comparison;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate.Stat;

import java.util.Objects;

/**
 * Matches a card whose power, toughness or mana value compares with {@code amount}, evaluated as the effect reading it
 * applies: "if the spell's mana value is less than or equal to the amount of life you gained this turn" (Bre of Clan
 * Stoutarm, {@code LifeGainedThisTurn}), "if its power is less than or equal to the sacrificed creature's power"
 * (Desperate Plea). The reader binds it with {@code AmountEvaluationService.bindAmounts}; unbound it matches nothing.
 *
 * @param stat       what of the card is compared
 * @param comparison how it compares with the amount
 * @param amount     the amount it is compared with
 */
public record CardStatAmountPredicate(Stat stat, Comparison comparison, DynamicAmount amount) implements CardPredicate {

    public CardStatAmountPredicate {
        Objects.requireNonNull(stat, "stat");
        Objects.requireNonNull(comparison, "comparison");
        Objects.requireNonNull(amount, "amount");
    }

    /** "With mana value [amount] or less". */
    public static CardStatAmountPredicate manaValueAtMost(DynamicAmount amount) {
        return new CardStatAmountPredicate(Stat.MANA_VALUE, Comparison.AT_MOST, amount);
    }

    /** "With mana value less than [amount]", "with lesser mana value". */
    public static CardStatAmountPredicate manaValueLessThan(DynamicAmount amount) {
        return new CardStatAmountPredicate(Stat.MANA_VALUE, Comparison.LESS_THAN, amount);
    }
}
