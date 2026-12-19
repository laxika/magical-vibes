package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;
import java.util.UUID;

/**
 * A {@link CostHandler} of a cost paid by sacrificing permanents the payer chooses, which an activation chooses one
 * permanent at a time ({@code SacrificeCostChoice}): how many it takes, which may be chosen next so the rest can still
 * be paid, and the prompt and messages of that choice. The permanents chosen are sacrificed together once every cost
 * is chosen ({@link PermanentSacrificePaymentSupport#sacrifice}).
 *
 * @param <C> the cost record this handler pays
 */
public interface SacrificeCostHandler<C extends CostEffect> extends CostHandler<C> {

    /** How many permanents paying {@code cost} with the X {@code xValue} takes, the number its choice counts down. */
    int count(CostContext context, C cost, int xValue);

    /**
     * The permanents that may be chosen next once {@code chosenSoFar} are chosen, each leaving the rest of the cost
     * payable.
     */
    default List<UUID> choosableNext(CostContext context, C cost, int xValue, List<UUID> chosenSoFar) {
        return candidates(context, cost, xValue).permanentIds().stream()
                .filter(id -> !chosenSoFar.contains(id))
                .toList();
    }

    /**
     * Checks that {@code chosen} may be chosen next once {@code chosenSoFar} are.
     *
     * @throws IllegalStateException naming what is wrong
     */
    void validateNext(CostContext context, C cost, int xValue, List<UUID> chosenSoFar, Permanent chosen);

    /**
     * Whether no choice is left with {@code remaining} permanents still to choose: choosing every permanent
     * {@link #choosableNext} offers completes the payment, so the permanents are chosen unasked.
     */
    default boolean forced(CostContext context, C cost, int xValue, List<UUID> chosenSoFar, int remaining) {
        return choosableNext(context, cost, xValue, chosenSoFar).size() <= remaining;
    }

    /** Whether {@code remaining} more permanents can still be chosen once {@code chosenSoFar} are. */
    default boolean canFinish(CostContext context, C cost, int xValue, List<UUID> chosenSoFar, int remaining) {
        return choosableNext(context, cost, xValue, chosenSoFar).size() >= remaining;
    }

    /** Why {@code cost} can't be paid, for a player who tries to anyway. */
    String cannotPayMessage(CostContext context, C cost, int xValue);

    /** The prompt that asks for the next permanent, {@code remaining} of them still to choose. */
    String prompt(C cost, List<UUID> chosenSoFar, int remaining);
}
