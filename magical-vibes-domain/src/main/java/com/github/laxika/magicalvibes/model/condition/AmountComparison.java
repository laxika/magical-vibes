package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.amount.Comparison;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.Objects;

/**
 * "If [an amount] is at least / at most / exactly / more than / less than [another amount]", both counted as the
 * condition is judged, wherever that is: as an ability resolves, as it triggers (an intervening "if", CR 603.4), as an
 * ability is activated or a spell is cast, and for a static ability's "as long as".
 *
 * <p>"Then if one or more of the chosen permanents are still on the battlefield" is {@code atLeast(new
 * PermanentSubjectCount(Subjects.allTargets()), 1)} after the step that may have removed them (Disorienting Choice); "if
 * that library contains exactly the chosen number of cards with the chosen name" compares the revealed cards with the
 * {@code XValue} a {@code ChooseNumberAtResolutionEffect} stored (Mindblaze).
 *
 * <p>An amount reads the condition's own controller, source, target, X and event value. One that reads what only a stack
 * entry records (the mana spent, what a step did, the triggering spell) is 0 where no entry resolves.
 */
public record AmountComparison(DynamicAmount amount, Comparison comparison, DynamicAmount other)
        implements CombinedCondition {

    public AmountComparison {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(comparison, "comparison");
        Objects.requireNonNull(other, "other");
    }

    /** "[amount] is [minimum] or more". */
    public static AmountComparison atLeast(DynamicAmount amount, int minimum) {
        return new AmountComparison(amount, Comparison.AT_LEAST, new Fixed(minimum));
    }

    /** "[amount] is [maximum] or less". */
    public static AmountComparison atMost(DynamicAmount amount, int maximum) {
        return new AmountComparison(amount, Comparison.AT_MOST, new Fixed(maximum));
    }

    /** "[amount] is exactly [number]". */
    public static AmountComparison exactly(DynamicAmount amount, int number) {
        return exactly(amount, new Fixed(number));
    }

    /** "[amount] is exactly [another amount]". */
    public static AmountComparison exactly(DynamicAmount amount, DynamicAmount other) {
        return new AmountComparison(amount, Comparison.EXACTLY, other);
    }

    /** "[amount] is greater than [another amount]". */
    public static AmountComparison greaterThan(DynamicAmount amount, DynamicAmount other) {
        return new AmountComparison(amount, Comparison.GREATER_THAN, other);
    }

    @Override
    public String conditionName() {
        return words(amount) + " " + comparison.words() + " " + words(other);
    }

    @Override
    public String conditionNotMetReason() {
        return words(amount) + " not " + comparison.words() + " " + words(other);
    }

    /** What an amount counts, for the game log: {@code ControllerLifeTotal} is "life total". */
    static String words(DynamicAmount amount) {
        return amount instanceof Fixed fixed ? String.valueOf(fixed.value())
                : amount.getClass().getSimpleName().replaceFirst("^Controller", "")
                .replaceAll("(?<=[a-z])(?=[A-Z])|(?<=^X)(?=V)", " ").toLowerCase();
    }
}
