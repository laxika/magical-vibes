package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * "Repeat the following process {@code N} times. Each opponent loses {@code lifeLoss} life unless
 * that player sacrifices a matching permanent of their choice or discards a card." Each opponent, in
 * APNAP order, chooses one of the three outcomes independently each iteration; a player who can
 * neither sacrifice a matching permanent nor discard simply loses life (they may always choose to
 * lose life). The default matching permanent is any nonland permanent. Resolved by
 * {@code TormentOfHailfireEffectHandler}.
 *
 * <p>When {@code fixedIterations} is {@code null}, {@code N} is the resolving stack entry's
 * {@code xValue} (Torment of Hailfire). When non-null, that fixed count is used instead
 * ({@link #once(int)} for a single pass — Nicol Bolas, the Deceiver +3).
 *
 * @param lifeLoss         life each affected player loses when they don't sacrifice or discard
 * @param fixedIterations  fixed pass count, or {@code null} to use the stack entry's {@code xValue}
 * @param sacrificePredicate permanents eligible for the sacrifice option, or {@code null} for
 *                           nonland permanents
 * @param discardCount     cards required for the discard alternative
 * @param dynamicIterations resolution-time pass count when no fixed count is supplied
 * @param deferChoices     whether every opponent makes all of their choices first, never picking the same
 *                         permanent or card twice, and the sacrifices, discards and life loss then happen
 *                         together (Rottenmouth Viper)
 * @param deferEachIteration whether, within each repetition of the process, every opponent makes their
 *                         choice before any sacrifice, discard or life loss of that repetition happens;
 *                         repetitions still follow one another (Torment of Hailfire)
 */
public record TormentOfHailfireEffect(int lifeLoss, Integer fixedIterations,
                                      PermanentPredicate sacrificePredicate, int discardCount,
                                      DynamicAmount dynamicIterations,
                                      boolean deferChoices, boolean deferEachIteration) implements CardEffect {

    public TormentOfHailfireEffect(int lifeLoss, Integer fixedIterations,
                                   PermanentPredicate sacrificePredicate, int discardCount,
                                   DynamicAmount dynamicIterations,
                                   boolean deferChoices) {
        this(lifeLoss, fixedIterations, sacrificePredicate, discardCount, dynamicIterations,
                deferChoices, false);
    }

    public TormentOfHailfireEffect(int lifeLoss, Integer fixedIterations,
                                   PermanentPredicate sacrificePredicate, int discardCount,
                                   DynamicAmount dynamicIterations) {
        this(lifeLoss, fixedIterations, sacrificePredicate, discardCount, dynamicIterations,
                false, false);
    }

    /** Uses the stack entry's {@code xValue} as the iteration count (Torment of Hailfire). */
    public TormentOfHailfireEffect(int lifeLoss) {
        this(lifeLoss, null, null, 1, null);
    }

    /** Uses a custom permanent filter for the sacrifice option. */
    public TormentOfHailfireEffect(int lifeLoss, PermanentPredicate sacrificePredicate) {
        this(lifeLoss, null, sacrificePredicate, 1, null);
    }

    /** Compatibility constructor for a fixed iteration count and sacrifice filter. */
    public TormentOfHailfireEffect(int lifeLoss, Integer fixedIterations,
                                   PermanentPredicate sacrificePredicate) {
        this(lifeLoss, fixedIterations, sacrificePredicate, 1, null);
    }

    public TormentOfHailfireEffect(int lifeLoss, Integer fixedIterations,
                                   DynamicAmount dynamicIterations) {
        this(lifeLoss, fixedIterations, null, 1, dynamicIterations);
    }

    public TormentOfHailfireEffect(int lifeLoss, Integer fixedIterations,
                                   PermanentPredicate sacrificePredicate, DynamicAmount dynamicIterations) {
        this(lifeLoss, fixedIterations, sacrificePredicate, 1, dynamicIterations);
    }

    /** One pass over each opponent (Nicol Bolas, the Deceiver +3). */
    public static TormentOfHailfireEffect once(int lifeLoss) {
        return new TormentOfHailfireEffect(lifeLoss, 1, null, 1, null);
    }

    /** One pass over each opponent with a custom sacrifice filter. */
    public static TormentOfHailfireEffect once(int lifeLoss, PermanentPredicate sacrificePredicate) {
        return new TormentOfHailfireEffect(lifeLoss, 1, sacrificePredicate, 1, null);
    }

    /** The same process, with all choices made before any sacrifice, discard or life loss happens. */
    public TormentOfHailfireEffect deferringChoices() {
        return new TormentOfHailfireEffect(lifeLoss, fixedIterations, sacrificePredicate, discardCount,
                dynamicIterations, true);
    }

    /** The same process, with all opponents choosing before any penalty of each repetition is applied. */
    public TormentOfHailfireEffect deferringChoicesEachIteration() {
        return new TormentOfHailfireEffect(lifeLoss, fixedIterations, sacrificePredicate, discardCount,
                dynamicIterations, false, true);
    }
}
