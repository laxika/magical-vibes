package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.Objects;

/**
 * The controller flips several coins: "flip a coin until you lose a flip" ({@link #untilLose()}), "flip a coin that
 * many times or until you lose a flip" ({@link #upTo}), "flip that many coins" ({@link #flip}), "flip N coins" where
 * only heads or tails matters ({@link #headsOrTails}), or one coin for each of several objects or players ("for each
 * blocking creature, flip a coin", "flip a coin for each opponent you have": {@link #forEach}; "flip a coin for each
 * creature" where only heads or tails matters: {@link #headsOrTailsForEach}); or each of several players flips one
 * ("each player flips a coin": {@link #eachFlips}).
 *
 * <p>Flips that stop at a loss are made one at a time, each its own flip; a counted flip that doesn't stop, and a flip
 * for each of several objects or players, is one flip of all the coins at once (Edgar, King of Figaro's ruling: an
 * effect that flips several coins at once is one set of flips), every coin flipped before any result is applied
 * (Rakdos, the Showstopper's rulings). The step records
 * {@link com.github.laxika.magicalvibes.model.StepKind#FLIP}: how many flips were won (or how many coins came up heads,
 * when no one wins them, CR 705.2), so "for each flip you won" after it reads {@code AmountThisWay(FLIP)}; a flip for
 * each object or player also records each flip with what it was for, so the steps after it act on "each creature whose
 * coin comes up tails" ({@code Subjects.flippedFor(false)}) or "that player" of each lost flip
 * ({@code Subjects.playersFlippedFor(false)}) together.
 *
 * @param coins      how many coins to flip, evaluated once; {@code null} for no limit (until a flip is lost) or for a
 *                   flip for each of {@code flipsFor}
 * @param stopAtLoss whether the flipping stops at the first lost flip
 * @param contested  whether the flipping player wins or loses each flip (CR 705.2); {@code false} when only heads or
 *                   tails matters, so no one wins (but Edgar, King of Figaro makes them won flips)
 * @param perWin     resolved once for each won flip (each heads): right after it for flips that stop at a loss, in
 *                   the flips' order after all of them for a set flipped at once; or {@code null}
 * @param perLoss    resolved once for each lost flip of a set flipped at once, in the flips' order; or {@code null}
 * @param allWins    resolved after the flips when no flip was lost ("if you win all the flips"); or {@code null}
 * @param flipsFor   what each coin is flipped for, one coin each; or {@code null} for a number of coins
 */
public record FlipUntilLoseEffect(DynamicAmount coins, boolean stopAtLoss, boolean contested, CardEffect perWin,
                                  CardEffect perLoss, CardEffect allWins, FlipsFor flipsFor) implements CardEffect {

    /**
     * The objects or players a coin is flipped for, one each: the controller flips one for each permanent
     * {@code permanents} names or each player {@code players} names, or each player {@code players} names flips their
     * own ({@code eachFlips}). Exactly one of the subjects is set; neither declares a target.
     */
    public record FlipsFor(PermanentSubject permanents, PlayerSubject players, boolean eachFlips) {

        public FlipsFor {
            if ((permanents == null) == (players == null)) {
                throw new IllegalArgumentException("Coins are flipped for permanents or for players");
            }
            if (eachFlips && players == null) {
                throw new IllegalArgumentException("Only players flip their own coins");
            }
            if (permanents != null && permanents.declaresTarget() || players != null && players.declaresTarget()) {
                throw new IllegalArgumentException("A coin flipped for each of a set targets nothing");
            }
        }
    }

    public FlipUntilLoseEffect {
        if (flipsFor != null && (coins != null || stopAtLoss || perWin != null || perLoss != null
                || allWins != null)) {
            throw new IllegalArgumentException("A flip for each of a set has no count and no branches; the steps after "
                    + "it read the flips' results");
        }
        if (flipsFor == null && coins == null && !stopAtLoss) {
            throw new IllegalArgumentException("Flips without a count stop at the first loss");
        }
        if (perLoss != null && stopAtLoss) {
            throw new IllegalArgumentException("Flips that stop at a loss have no per-loss effect");
        }
        if (!contested && (perLoss != null || allWins != null || stopAtLoss)) {
            throw new IllegalArgumentException("Heads-or-tails flips are neither won nor lost (CR 705.2)");
        }
    }

    public FlipUntilLoseEffect(DynamicAmount coins, boolean stopAtLoss, boolean contested, CardEffect perWin,
                               CardEffect perLoss, CardEffect allWins) {
        this(coins, stopAtLoss, contested, perWin, perLoss, allWins, null);
    }

    /**
     * "For each blocking creature, flip a coin. If you win the flip, ... that creature": the controller flips a coin for
     * each permanent {@code permanents} names as it resolves, all at once, each won or lost (CR 705.2); what is done to
     * "that creature" is a later step over {@code Subjects.flippedFor(true)} or {@code flippedFor(false)}.
     */
    public static FlipUntilLoseEffect forEach(PermanentSubject permanents) {
        return new FlipUntilLoseEffect(null, false, true, null, null, null,
                new FlipsFor(Objects.requireNonNull(permanents, "permanents"), null, false));
    }

    /**
     * "Flip a coin for each opponent you have. For each flip you win, ... For each flip you lose, ... that player": the
     * controller flips a coin for each player {@code players} names, all at once, each won or lost (CR 705.2); the
     * results are later steps over {@code AmountThisWay(FLIP)} (the flips won) and
     * {@code Subjects.playersFlippedFor(heads)}.
     */
    public static FlipUntilLoseEffect forEach(PlayerSubject players) {
        return new FlipUntilLoseEffect(null, false, true, null, null, null,
                new FlipsFor(null, Objects.requireNonNull(players, "players"), false));
    }

    /**
     * "Flip a coin for each creature. Destroy each creature whose coin comes up tails": as
     * {@link #forEach(PermanentSubject)}, but only heads or tails matters, so no one wins or loses the flips (CR 705.2).
     */
    public static FlipUntilLoseEffect headsOrTailsForEach(PermanentSubject permanents) {
        return new FlipUntilLoseEffect(null, false, false, null, null, null,
                new FlipsFor(Objects.requireNonNull(permanents, "permanents"), null, false));
    }

    /**
     * "Each player flips a coin. Each player whose coin comes up tails ...": each player {@code players} names flips
     * their own coin, in APNAP order, before any result is applied; only heads or tails matters, so no one wins or
     * loses the flips (CR 705.2). The tails players are {@code Subjects.playersFlippedFor(false)}.
     */
    public static FlipUntilLoseEffect eachFlips(PlayerSubject players) {
        return new FlipUntilLoseEffect(null, false, false, null, null, null,
                new FlipsFor(null, Objects.requireNonNull(players, "players"), true));
    }

    /** "Flip a coin until you lose a flip." */
    public static FlipUntilLoseEffect untilLose() {
        return new FlipUntilLoseEffect(null, true, true, null, null, null);
    }

    /** "Flip a coin that many times or until you lose a flip, whichever comes first. If you win all the flips, …" */
    public static FlipUntilLoseEffect upTo(DynamicAmount coins, CardEffect allWins) {
        return new FlipUntilLoseEffect(coins, true, true, null, null, allWins);
    }

    /**
     * "Flip that many coins. For each flip you win, … For each flip you lose, … If you won them all, …"; any branch may
     * be {@code null}.
     */
    public static FlipUntilLoseEffect flip(DynamicAmount coins, CardEffect perWin, CardEffect perLoss,
                                           CardEffect allWins) {
        return new FlipUntilLoseEffect(coins, false, true, perWin, perLoss, allWins);
    }

    /** "Flip N coins. For each flip you win, …" */
    public static FlipUntilLoseEffect flip(int coins, CardEffect perWin) {
        return flip(new Fixed(coins), perWin, null, null);
    }

    /** "Flip N coins. … for each coin that comes up heads": no one wins or loses these flips (CR 705.2). */
    public static FlipUntilLoseEffect headsOrTails(int coins, CardEffect perHeads) {
        return new FlipUntilLoseEffect(new Fixed(coins), false, false, perHeads, null, null);
    }

    /** Delegates to whichever branch targets, so its target is chosen as the ability goes on the stack. */
    @Override
    public TargetSpec targetSpec() {
        for (CardEffect branch : new CardEffect[]{perWin, perLoss, allWins}) {
            if (branch != null && branch.targetSpec().declaredTarget() != null) {
                return branch.targetSpec();
            }
        }
        return TargetSpec.NONE;
    }
}
