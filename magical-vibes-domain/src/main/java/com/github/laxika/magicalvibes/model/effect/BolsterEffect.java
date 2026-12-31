package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.List;

/**
 * "Bolster N": the controller chooses a creature with the least toughness, or tied for it, among those they control and
 * puts N +1/+1 counters on it (CR 701.39a). The effect only says how many: its {@link #followingSteps}, the choice among
 * those creatures and the counters, do it, so "that creature" of a later step is {@code Subjects.thisWay(StepKind.CHOOSE)}.
 */
public record BolsterEffect(DynamicAmount amount) implements CardEffect {

    public BolsterEffect(int amount) {
        this(new Fixed(amount));
    }

    /** The choice among {@code leastTough}, the controller's creatures with the least toughness, and the counters. */
    public static List<CardEffect> followingSteps(PermanentSubject leastTough, int counters) {
        return List.of(ChoosePermanentsEffect.exactly(1, leastTough, "a creature to bolster"),
                new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.PLUS_ONE_PLUS_ONE, counters));
    }
}
