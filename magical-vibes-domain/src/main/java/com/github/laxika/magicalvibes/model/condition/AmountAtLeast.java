package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import java.util.Objects;

/**
 * "If [an amount] is at least N", counted for the resolving entry as the condition is judged: "then if one or more of
 * the chosen permanents are still on the battlefield" is {@code new AmountAtLeast(new PermanentSubjectCount(
 * Subjects.allTargets()), 1)} after the step that may have removed them (Disorienting Choice). Use it with a
 * {@code ConditionalEffect} on a resolving entry; with none to count for it is not met.
 *
 * @param amount  what is counted, read for the resolving entry
 * @param minimum the least it must be
 */
public record AmountAtLeast(DynamicAmount amount, int minimum) implements Condition {

    public AmountAtLeast {
        Objects.requireNonNull(amount, "amount");
    }

    @Override
    public String conditionName() {
        return "amount is at least " + minimum;
    }

    @Override
    public String conditionNotMetReason() {
        return "amount is less than " + minimum;
    }
}
