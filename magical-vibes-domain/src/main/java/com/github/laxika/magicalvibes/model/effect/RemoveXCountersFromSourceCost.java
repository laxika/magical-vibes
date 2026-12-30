package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PaidWith;

/**
 * Cost that removes counters of the given type from the source permanent, the number removed riding along on the
 * activation as its {@code xValue} so an ability effect can read it back with an {@code XValue} amount.
 *
 * <p>The X form ({@link #RemoveXCountersFromSourceCost(CounterType)}) is "Remove X theft counters from this
 * enchantment: ..." (Night Dealings): X is announced as the ability is activated, bounded by the counters actually on
 * the source, so the client prompts for it the way it prompts for a variable loyalty cost. The all form
 * ({@link #all(CounterType)}) is "Remove all eyeball counters from Jar of Eyeballs: ..." (Jar of Eyeballs): there is no
 * X to announce; the counters on the source when the cost is paid are all removed (none is a legal payment) and their
 * number becomes the ability's X.
 *
 * @param counterType           the kind of counter removed
 * @param all                   whether every counter of that kind is removed instead of an announced X
 * @param fromGrantingEquipment with {@code all}, whether the counters are removed from the Equipment that granted the
 *                              ability instead of from the permanent activating it (Hankyu's "Remove all aim counters
 *                              from Hankyu", activated by the equipped creature)
 */
public record RemoveXCountersFromSourceCost(CounterType counterType, boolean all, boolean fromGrantingEquipment)
        implements CostEffect {

    public RemoveXCountersFromSourceCost {
        if (fromGrantingEquipment && !all) {
            throw new IllegalArgumentException("Only the all form removes the granting Equipment's counters");
        }
    }

    /** "Remove X {@code counterType} counters from this permanent", X announced as the ability is activated. */
    public RemoveXCountersFromSourceCost(CounterType counterType) {
        this(counterType, false, false);
    }

    /** "Remove all {@code counterType} counters from this permanent"; the number removed becomes X. */
    public static RemoveXCountersFromSourceCost all(CounterType counterType) {
        return new RemoveXCountersFromSourceCost(counterType, true, false);
    }

    /** "Remove all {@code counterType} counters from [the granting Equipment]" (Hankyu); the number removed becomes X. */
    public static RemoveXCountersFromSourceCost allFromGrantingEquipment(CounterType counterType) {
        return new RemoveXCountersFromSourceCost(counterType, true, true);
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.NOT_FOR_SPELLS;
    }
}
