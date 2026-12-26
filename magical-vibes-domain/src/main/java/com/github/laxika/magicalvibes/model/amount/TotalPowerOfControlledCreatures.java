package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * The sum of the effective power of the creatures controlled by the amount's controller that
 * match the optional filter.
 *
 * <p>With {@code declaredAttackersOnly} the sum is taken over the creatures declared as attackers: as an attack ability
 * triggers from the battlefield, and as it resolves over those it recorded ("their total power"): a creature that has
 * since left combat still counts, and one that has left the battlefield counts with its last known power.</p>
 */
public record TotalPowerOfControlledCreatures(PermanentPredicate filter, boolean declaredAttackersOnly)
        implements DynamicAmount {

    public TotalPowerOfControlledCreatures(PermanentPredicate filter) {
        this(filter, false);
    }

    public TotalPowerOfControlledCreatures() {
        this(null, false);
    }

    /** Total power of the declared attackers matching {@code filter}. */
    public static TotalPowerOfControlledCreatures declaredAttackers(PermanentPredicate filter) {
        return new TotalPowerOfControlledCreatures(filter, true);
    }

    @Override
    public boolean isEventFact() {
        return declaredAttackersOnly;
    }
}
