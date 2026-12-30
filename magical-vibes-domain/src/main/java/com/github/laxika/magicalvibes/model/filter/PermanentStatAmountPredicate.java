package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.amount.Comparison;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;

import java.util.Objects;

/**
 * Matches a permanent whose power, toughness or mana value compares with {@code amount}, the amount evaluated once as
 * the effect reading it applies (CR 608.2h): "power greater than target creature's power" (Fell the Mighty), "power less
 * than that creature's power" (Mandate of Abaddon), "power greater than or equal to the chosen number" (Expel the
 * Interlopers), "toughness less than the exploited creature's toughness" (Profaner of the Dead). The reader binds it with
 * {@code AmountEvaluationService.bindAmounts} into a fixed bound: a resolving handler with the resolving entry, the block
 * check with the restriction's source for "creatures with power less than the number of Islands you control can't block
 * this creature" (Kraken of the Straits, counted as blockers are declared). Unbound it matches nothing.
 *
 * @param stat       what of the permanent is compared
 * @param comparison how it compares with the amount
 * @param amount     the amount it is compared with
 */
public record PermanentStatAmountPredicate(Stat stat, Comparison comparison, DynamicAmount amount)
        implements PermanentPowerToughnessPredicate {

    /** What of the permanent {@link PermanentStatAmountPredicate} compares. */
    public enum Stat {
        POWER,
        TOUGHNESS,
        MANA_VALUE;

        /** The stat as a card writes it: "mana value". */
        public String words() {
            return name().toLowerCase().replace('_', ' ');
        }
    }

    public PermanentStatAmountPredicate {
        Objects.requireNonNull(stat, "stat");
        Objects.requireNonNull(comparison, "comparison");
        Objects.requireNonNull(amount, "amount");
    }

    /** "With power [toughness, mana value] less than [amount]". */
    public static PermanentStatAmountPredicate lessThan(Stat stat, DynamicAmount amount) {
        return new PermanentStatAmountPredicate(stat, Comparison.LESS_THAN, amount);
    }

    /** "With power [toughness, mana value] [amount] or less". */
    public static PermanentStatAmountPredicate atMost(Stat stat, DynamicAmount amount) {
        return new PermanentStatAmountPredicate(stat, Comparison.AT_MOST, amount);
    }

    /** "With power [toughness, mana value] greater than or equal to [amount]". */
    public static PermanentStatAmountPredicate atLeast(Stat stat, DynamicAmount amount) {
        return new PermanentStatAmountPredicate(stat, Comparison.AT_LEAST, amount);
    }

    /** "With power [toughness, mana value] greater than [amount]". */
    public static PermanentStatAmountPredicate greaterThan(Stat stat, DynamicAmount amount) {
        return new PermanentStatAmountPredicate(stat, Comparison.GREATER_THAN, amount);
    }
}
