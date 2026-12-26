package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * The number of battlefield permanents matching the predicate within the given scope.
 * {@code excludeSource} models "each <em>other</em> …" wordings — the source permanent
 * itself is never counted even when it matches.
 *
 * <p>{@link #declaredAttackers} counts the creatures "you" declared as attackers: as an attack ability triggers from
 * the battlefield, those attacking the player or planeswalker the event names when it names one, and once the ability
 * is on the stack as it recorded them.
 */
public record PermanentCount(PermanentPredicate filter, CountScope scope,
                             boolean excludeSource, boolean declaredAttackersOnly) implements DynamicAmount {

    public PermanentCount(PermanentPredicate filter, CountScope scope, boolean excludeSource) {
        this(filter, scope, excludeSource, false);
    }

    public PermanentCount(PermanentPredicate filter, CountScope scope) {
        this(filter, scope, false);
    }

    /** "The number of lands you control". */
    public static PermanentCount landsYouControl() {
        return new PermanentCount(new PermanentIsLandPredicate(), CountScope.CONTROLLER);
    }

    /** "The number of creatures you control". */
    public static PermanentCount creaturesYouControl() {
        return new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER);
    }

    /** The creatures matching {@code filter} you attacked with. */
    public static PermanentCount declaredAttackers(PermanentPredicate filter) {
        return new PermanentCount(filter, CountScope.CONTROLLER, false, true);
    }

    @Override
    public boolean isEventFact() {
        return declaredAttackersOnly;
    }
}
