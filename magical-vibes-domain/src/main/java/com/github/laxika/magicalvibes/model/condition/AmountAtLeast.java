package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import java.util.Objects;

/**
 * "If [an amount] is at least N", counted for the resolving entry as the condition is judged: "then if one or more of
 * the chosen permanents are still on the battlefield" is {@code new AmountAtLeast(new PermanentSubjectCount(
 * Subjects.allTargets()), 1)} after the step that may have removed them (Disorienting Choice). Use it with a
 * {@code ConditionalEffect} on a resolving entry; with none to count for it is not met.
 *
 * <p>{@code minimumAmount} is a minimum that is itself counted for the resolving entry as the condition is judged
 * ({@link #atLeast(DynamicAmount, DynamicAmount)}). Two of them in opposite directions compare two amounts for
 * equality: "if that library contains exactly the chosen number of cards with the chosen name" is
 * {@code AllOf(atLeast(named, new XValue()), atLeast(new XValue(), named))}, {@code named} being
 * {@code AmountThisWay.revealedCards(new CardHasNameChosenThisResolutionPredicate())} after a whole-library reveal and
 * the number a {@code ChooseNumberAtResolutionEffect} stored as the entry's X (Mindblaze).
 *
 * @param amount        what is counted, read for the resolving entry
 * @param minimum       the least it must be; unread with a {@code minimumAmount}
 * @param minimumAmount the least it must be, counted for the resolving entry; {@code null} for {@code minimum}
 */
public record AmountAtLeast(DynamicAmount amount, int minimum, DynamicAmount minimumAmount) implements Condition {

    public AmountAtLeast {
        Objects.requireNonNull(amount, "amount");
    }

    public AmountAtLeast(DynamicAmount amount, int minimum) {
        this(amount, minimum, null);
    }

    /** "If [an amount] is at least [another amount]", both counted for the resolving entry. */
    public static AmountAtLeast atLeast(DynamicAmount amount, DynamicAmount minimum) {
        return new AmountAtLeast(amount, 0, Objects.requireNonNull(minimum, "minimum"));
    }

    @Override
    public String conditionName() {
        return minimumAmount != null ? "amount is at least the compared amount" : "amount is at least " + minimum;
    }

    @Override
    public String conditionNotMetReason() {
        return minimumAmount != null ? "amount is less than the compared amount" : "amount is less than " + minimum;
    }
}
