package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Perpetually modifies the power and toughness of a target creature's runtime card.
 *
 * @param declaredTarget what the target may be when {@code subject} declares one: {@link TargetPredicates#creature()},
 *                       or any permanent ("target Soldier", {@link #onAnyPermanent()}); {@code null} otherwise
 */
public record PerpetuallyBoostTargetCreatureEffect(int powerBoost, int toughnessBoost,
                                                   PermanentPredicate filter, PermanentSubject subject,
                                                   TargetPredicate declaredTarget)
        implements CardEffect {

    public PerpetuallyBoostTargetCreatureEffect {
        declaredTarget = subject.declaresTarget() ? declaredTarget : null;
    }

    public PerpetuallyBoostTargetCreatureEffect(int powerBoost, int toughnessBoost, PermanentPredicate filter) {
        this(powerBoost, toughnessBoost, filter, Subjects.target(), TargetPredicates.creature());
    }

    /** "It perpetually gets +X/+Y": the creature {@code subject} names, with no target of its own. */
    public PerpetuallyBoostTargetCreatureEffect(PermanentSubject subject, int powerBoost, int toughnessBoost) {
        this(powerBoost, toughnessBoost, null, subject, TargetPredicates.creature());
    }

    public PerpetuallyBoostTargetCreatureEffect(int powerBoost, int toughnessBoost) {
        this(powerBoost, toughnessBoost, new PermanentControlledBySourceControllerPredicate());
    }

    /** This boost with its target allowed to be any permanent {@link #filter} matches, not only a creature. */
    public PerpetuallyBoostTargetCreatureEffect onAnyPermanent() {
        return new PerpetuallyBoostTargetCreatureEffect(powerBoost, toughnessBoost, filter, subject,
                TargetPredicates.permanent());
    }

    @Override
    public TargetSpec targetSpec() {
        return declaredTarget == null ? TargetSpec.NONE : TargetSpec.benign(declaredTarget, filter);
    }
}
