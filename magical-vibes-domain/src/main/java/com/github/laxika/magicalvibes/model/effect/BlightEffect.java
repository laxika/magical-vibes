package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCanHaveCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.ArrayList;
import java.util.List;

/**
 * "Blight N": the player puts N -1/-1 counters on a creature they control (CR 701.68a). The effect only says who
 * blights: its {@link #followingSteps}, the choice, the counters and what follows them, do it. "That creature" of what
 * follows is the one chosen ({@code Subjects.thisWay(StepKind.CHOOSE)}, CR 701.68c), and "if you do" holds once one was
 * chosen, whatever became of the counters (CR 118.12). Wrap it in {@link MayEffect} for "you may blight N"; it isn't
 * offered to a player with no creature the counters could be put on (CR 701.68b).
 *
 * @param count             number of -1/-1 counters to put on the chosen creature
 * @param thenEffect        "if you do, ...", or {@code null}
 * @param thenEffectTargets whether {@code thenEffect} is a reflexive ability of its own ("when you do", CR 603.12)
 * @param player            who blights: the controller by default, or target player ({@link #byTargetPlayer})
 */
public record BlightEffect(int count, CardEffect thenEffect, boolean thenEffectTargets,
                          PlayerSubject player) implements CardEffect {

    public BlightEffect(int count, CardEffect thenEffect) {
        this(count, thenEffect, false);
    }

    public BlightEffect(int count, CardEffect thenEffect, boolean thenEffectTargets) {
        this(count, thenEffect, thenEffectTargets, Subjects.you());
    }

    /** "Target player blights N" (Champion of the Weird). */
    public static BlightEffect byTargetPlayer(int count) {
        return new BlightEffect(count, null, false, Subjects.targetPlayer());
    }

    /** {@code blighter} chooses the creature and puts the counters on it, then what follows blighting happens. */
    public List<CardEffect> followingSteps(PlayerSubject blighter) {
        List<CardEffect> steps = new ArrayList<>();
        steps.add(ChoosePermanentsEffect.eachChoosesOne(blighter, Subjects.controlledBy(blighter,
                new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                        new PermanentCanHaveCountersPredicate(CounterType.MINUS_ONE_MINUS_ONE)))), "a creature to blight"));
        steps.add(new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.MINUS_ONE_MINUS_ONE, count)
                .placedByEachController());
        if (thenEffect != null) {
            steps.add(thenEffectTargets ? new QueueReflexiveAbilityEffect(thenEffect) : thenEffect);
        }
        return List.copyOf(steps);
    }

    @Override
    public TargetSpec targetSpec() {
        return player.declaresTarget() ? TargetSpec.harmful(TargetPredicates.player()) : TargetSpec.NONE;
    }
}
