package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Rolls a d20 and resolves the branch matching the result range. With a {@code diceCount} above one, that many d20 are
 * rolled, all but the highest are ignored, and only the kept one counts as rolled (CR 706.6).
 */
public record RollD20Effect(CardEffect zeroOrLess, CardEffect oneToNine, CardEffect tenToNineteen,
                            CardEffect twenty, DynamicAmount amountToSubtract,
                            DynamicAmount amountToAdd, int firstBranchMax, boolean repeatOnHighBranch,
                            boolean twentyUsesRawResult, int diceCount)
        implements CardEffect {

    public RollD20Effect {
        if (firstBranchMax < 1 || firstBranchMax > 19) {
            throw new IllegalArgumentException("The first d20 branch must end between 1 and 19");
        }
        if (diceCount < 1) {
            throw new IllegalArgumentException("At least one d20 must be rolled");
        }
    }

    /** Creates the standard 1-9, 10-19, and 20 ranges. */
    public RollD20Effect(CardEffect oneToNine, CardEffect tenToNineteen, CardEffect twenty) {
        this(null, oneToNine, tenToNineteen, twenty, null, null, 9, false, false, 1);
    }

    /** Creates four branches for results 1, 2-9, 10-19, and 20. */
    public RollD20Effect(CardEffect one, CardEffect twoToNine, CardEffect tenToNineteen,
                         CardEffect twenty) {
        this(one, twoToNine, tenToNineteen, twenty, new Fixed(1), null, 8, false, true, 1);
    }

    /** Creates a two-outcome roll with the second branch covering results 10 through 20. */
    public RollD20Effect(CardEffect oneToNine, CardEffect tenToTwenty) {
        this(null, oneToNine, tenToTwenty, null, null, null, 9, false, false, 1);
    }

    /** Creates a roll whose high branch may be followed by another roll. */
    public static RollD20Effect withRepeatOnHighBranch(CardEffect lowBranch, CardEffect highBranch,
                                                        int lowBranchMax) {
        return new RollD20Effect(null, lowBranch, highBranch, null, null, null, lowBranchMax, true, false, 1);
    }

    /** Creates a two-outcome roll whose result is increased by the evaluated amount. */
    public static RollD20Effect withAddedAmount(DynamicAmount amountToAdd,
                                                 CardEffect lowBranch, CardEffect highBranch) {
        return new RollD20Effect(null, lowBranch, highBranch, null, null, amountToAdd,
                14, false, false, 1);
    }

    /** Creates a roll whose result is reduced by an amount before branch selection. */
    public static RollD20Effect withSubtractedAmount(DynamicAmount amountToSubtract,
                                                       CardEffect zeroOrLess, CardEffect oneToNine,
                                                       CardEffect tenToNineteen, CardEffect twenty) {
        return new RollD20Effect(zeroOrLess, oneToNine, tenToNineteen, twenty,
                amountToSubtract, null, 9, false, false, 1);
    }

    /** "Roll {@code diceCount} d20 and ignore the lower roll": two outcomes for the highest result. */
    public static RollD20Effect keepingHighest(int diceCount, CardEffect lowBranch, CardEffect highBranch,
                                               int lowBranchMax) {
        return new RollD20Effect(null, lowBranch, highBranch, null, null, null, lowBranchMax, false, false, diceCount);
    }

    /** Backward-compatible full constructor with ordinary natural-20 branch semantics. */
    public RollD20Effect(CardEffect zeroOrLess, CardEffect oneToNine, CardEffect tenToNineteen,
                         CardEffect twenty, DynamicAmount amountToSubtract, int firstBranchMax,
                         boolean repeatOnHighBranch) {
        this(zeroOrLess, oneToNine, tenToNineteen, twenty, amountToSubtract, null,
                firstBranchMax, repeatOnHighBranch, false, 1);
    }

    public RollD20Effect copyForRepeat() {
        return new RollD20Effect(zeroOrLess, oneToNine, tenToNineteen, twenty,
                amountToSubtract, amountToAdd, firstBranchMax, repeatOnHighBranch, twentyUsesRawResult, diceCount);
    }

    /** The target cards of its outcomes, chosen before the roll. */
    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return EffectResolution.graveyardTargets(
                Stream.of(zeroOrLess, oneToNine, tenToNineteen, twenty).filter(Objects::nonNull).toList());
    }

    @Override
    public TargetSpec targetSpec() {
        TargetSpec implicitSourceSpec = TargetSpec.NONE;
        for (CardEffect branch : new CardEffect[]{zeroOrLess, oneToNine, tenToNineteen, twenty}) {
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

    @Override
    public boolean targetsChosenByReflexiveAbility() {
        List<CardEffect> branches = Stream.of(zeroOrLess, oneToNine, tenToNineteen, twenty)
                .filter(Objects::nonNull).toList();
        return branches.stream().anyMatch(CardEffect::targetsChosenByReflexiveAbility)
                && branches.stream().noneMatch(branch -> !branch.targetsChosenByReflexiveAbility()
                && branch.targetSpec().declaredTarget() != null);
    }
}
