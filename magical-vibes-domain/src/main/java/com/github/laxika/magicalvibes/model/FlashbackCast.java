package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;

/**
 * Flashback: cast this spell from the graveyard for its flashback cost,
 * then exile it instead of putting it anywhere else (CR 702.34a).
 */
public record FlashbackCast(ManaCastingCost mana, List<CostEffect> costs, Condition availabilityCondition) implements CastingOption {

    public FlashbackCast(List<CostEffect> costs) {
        this(null, costs, null);
    }

    /** Flashback for {@code manaCost} and {@code costs}. */
    public FlashbackCast(String manaCost, List<CostEffect> costs) {
        this(new ManaCastingCost(manaCost), costs, null);
    }

    /**
     * Convenience constructor for pure mana flashback (the common case).
     */
    public FlashbackCast(String manaCost) {
        this(manaCost, (Condition) null);
    }

    public FlashbackCast(String manaCost, Condition availabilityCondition) {
        this(new ManaCastingCost(manaCost), List.of(), availabilityCondition);
    }

}
