package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;
import java.util.Objects;

/**
 * One of the costs a spell is cast for with the objects its caster chose to pay it: none for a cost that takes none,
 * or while the cast still asks for them.
 */
public record ChosenCost(CostEffect cost, CostObjects objects) {

    public ChosenCost {
        Objects.requireNonNull(cost, "cost");
        Objects.requireNonNull(objects, "objects");
    }

    /** Each of {@code costs} with no objects chosen. */
    public static List<ChosenCost> withoutObjects(List<CostEffect> costs) {
        return costs.stream().map(cost -> new ChosenCost(cost, CostObjects.NONE)).toList();
    }
}
