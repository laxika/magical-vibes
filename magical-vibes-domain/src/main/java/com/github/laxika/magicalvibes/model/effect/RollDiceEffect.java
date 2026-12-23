package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * "Roll a d{@code sides}" / "roll N d{@code sides}": one roll of ordinary dice (a d20 is a {@link RollD20Effect}).
 *
 * <p>A roll of one die records its result as the resolving entry's X value, so the card's following steps read "where
 * X is the result" as {@code XValue}; the entry's event value is left alone, so a step can still compare the result
 * with the triggering event's amount (Sword of Hours). A roll of several dice leaves X alone too, as X may be the
 * number of dice.
 *
 * @param diceCount      how many dice are rolled
 * @param sides          the number of sides of each die
 * @param branches       empty, or what each result does, a die showing N resolving the Nth; {@code null} for a result
 *                       that does nothing
 * @param trackedResult  the result whose number of dice is recorded as the entry's event value, or {@code null}
 * @param activationCost {@code true} when the roll is part of the ability's activation cost ("{6}, Roll a d8:
 *                       Monstrosity X"), made as the ability is activated rather than as it resolves
 */
public record RollDiceEffect(DynamicAmount diceCount, int sides, List<CardEffect> branches, Integer trackedResult,
                             boolean activationCost) implements CardEffect {

    private static final DynamicAmount ONE = new Fixed(1);

    public RollDiceEffect {
        Objects.requireNonNull(diceCount, "diceCount");
        if (sides < 2) {
            throw new IllegalArgumentException("A die must have at least two sides");
        }
        branches = Collections.unmodifiableList(new ArrayList<>(branches));
        if (!branches.isEmpty() && branches.size() != sides) {
            throw new IllegalArgumentException("A d" + sides + " roll requires zero or exactly " + sides + " branches");
        }
        if (trackedResult != null && (trackedResult < 1 || trackedResult > sides)) {
            throw new IllegalArgumentException("The tracked result must be between 1 and " + sides);
        }
        if (activationCost && !branches.isEmpty()) {
            throw new IllegalArgumentException("A roll made as an activation cost has no branches");
        }
    }

    /** Rolls one die, its result read by the following steps as X. */
    public RollDiceEffect(int sides) {
        this(ONE, sides, List.of(), null, false);
    }

    /** Rolls one die and resolves the branch of its result. */
    public RollDiceEffect(int sides, List<CardEffect> branches) {
        this(ONE, sides, branches, null, false);
    }

    /** Rolls dice whose results do nothing by themselves; dice-roll triggers still see each one. */
    public RollDiceEffect(DynamicAmount diceCount, int sides) {
        this(diceCount, sides, List.of(), null, false);
    }

    /** Rolls dice and resolves the branch of each result. */
    public RollDiceEffect(DynamicAmount diceCount, int sides, List<CardEffect> branches) {
        this(diceCount, sides, branches, null, false);
    }

    /** Records how many dice show {@code result} as the entry's event value for a following step. */
    public RollDiceEffect withTrackedResult(int result) {
        return new RollDiceEffect(diceCount, sides, branches, result, activationCost);
    }

    /** The same roll as part of its ability's activation cost. */
    public RollDiceEffect asActivationCost() {
        return new RollDiceEffect(diceCount, sides, branches, trackedResult, true);
    }

    /** Whether the instruction rolls a single die, whose result is recorded as X. */
    public boolean rollsOneDie() {
        return ONE.equals(diceCount);
    }

    @Override
    public TargetSpec targetSpec() {
        TargetSpec implicitSourceSpec = TargetSpec.NONE;
        for (CardEffect branch : branches) {
            if (branch == null) {
                continue;
            }
            TargetSpec branchSpec = branch.targetSpec();
            if (branchSpec.declaredTarget() != null) {
                return branchSpec;
            }
            if (branchSpec.selfTargeting()) {
                implicitSourceSpec = branchSpec;
            }
        }
        return implicitSourceSpec;
    }
}
