package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A {@link CostHandler} of a cost paid with permanents the payer chooses, which an activation or a resolution chooses
 * one permanent at a time ({@code PermanentCostChoice}): how much it takes, which permanent may be chosen next so the
 * rest can still be paid, how much each one chosen pays, and the prompt and messages of that choice. A choice counts
 * down {@link #count}, each permanent chosen paying its {@link #weight} (one, or a creature's power for crew).
 *
 * @param <C> the cost record this handler pays
 */
public interface ChosenPermanentsCostHandler<C extends CostEffect> extends CostHandler<C> {

    /** What paying a cost does to the permanents chosen for it, as far as they could pay another cost too. */
    enum PermanentUse {

        /** Taps them: they can't be tapped for another cost, but may leave for one paid later. */
        TAPS,

        /** Moves them off the battlefield: they can't leave for another cost. */
        MOVES,

        /** Neither, so they may pay any other cost as well. */
        KEEPS
    }

    /** What paying this cost does to the permanents chosen for it. */
    PermanentUse permanentUse();

    /** Whether an activation chooses the permanents of {@code cost} one at a time rather than all at once. */
    default boolean oneByOne(C cost) {
        return true;
    }

    /** Whether {@code cost} takes permanents whoever controls them. */
    default boolean anyController(C cost) {
        return false;
    }

    /** Whether more permanents may be chosen once enough are to pay {@code cost} (CR 702.122a). */
    default boolean mayTakeMore(C cost) {
        return false;
    }

    /** How much paying {@code cost} with the X {@code xValue} takes, the amount its choice counts down. */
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
     * Why {@code chosen} can't be chosen next once {@code chosenSoFar} are, empty when it can.
     */
    Optional<GameText> checkNext(CostContext context, C cost, int xValue, List<UUID> chosenSoFar, Permanent chosen);

    @Override
    default List<UUID> taken(CostContext context, C cost, CostObjects objects) {
        return permanentUse() == PermanentUse.MOVES ? objects.permanentIds() : List.of();
    }

    /** How much of {@link #count} choosing {@code chosen} pays: one permanent, unless the cost counts otherwise. */
    default int weight(CostContext context, C cost, Permanent chosen) {
        return 1;
    }

    /**
     * Whether no choice is left with {@code remaining} still to pay: choosing every permanent {@link #choosableNext}
     * offers completes the payment, so the permanents are chosen unasked.
     */
    default boolean forced(CostContext context, C cost, int xValue, List<UUID> chosenSoFar, int remaining) {
        return choosableNext(context, cost, xValue, chosenSoFar).size() <= remaining;
    }

    /**
     * The permanents chosen unasked once {@link #forced}, in order: every permanent {@link #choosableNext} offers,
     * unless a pick of one permanent pays only part of what it can (a counter cost names a permanent once for each
     * counter it removes from it).
     */
    default List<UUID> forcedPicks(CostContext context, C cost, int xValue, List<UUID> chosenSoFar, int remaining) {
        return choosableNext(context, cost, xValue, chosenSoFar);
    }

    /** Whether {@code remaining} can still be paid once {@code chosenSoFar} are chosen. */
    default boolean canFinish(CostContext context, C cost, int xValue, List<UUID> chosenSoFar, int remaining) {
        return choosableNext(context, cost, xValue, chosenSoFar).size() >= remaining;
    }

    @Override
    default Optional<GameText> cannotPay(CostContext context, C cost, int xValue) {
        return canPay(context, cost, xValue) ? Optional.empty()
                : Optional.of(GameText.plain(cannotPayMessage(context, cost, xValue)));
    }

    /** Why {@code cost} can't be paid, for a player who tries to anyway. */
    String cannotPayMessage(CostContext context, C cost, int xValue);

    /** The prompt that asks for the next permanent, {@code remaining} still to pay. */
    String prompt(C cost, List<UUID> chosenSoFar, int remaining);
}
