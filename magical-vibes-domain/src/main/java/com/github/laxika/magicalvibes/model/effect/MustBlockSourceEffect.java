package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;
import java.util.UUID;

/**
 * When resolved, the blocker must block a permanent this turn if able, or only this combat when
 * {@code untilEndOfCombat} is true. The permanent is {@code sourcePermanentId} when set (an activated ability snapshots
 * its source as it is activated), else the one {@code blocked} names on the stack entry: the ability's source
 * ({@link Subjects#source()}: "target creature blocks this creature", an attacker's own or temporarily granted
 * attack ability, Giant Ambush Beetle's enters ability) or the permanent the trigger event was about
 * ({@link Subjects#triggering()}: an Equipment's "whenever equipped creature attacks, you may have target
 * creature block it", Grappling Hook), read as the ability resolves. The blocker is the effect's target
 * ({@link Subjects#target()}, the default), else each creature {@code blockers} names, which declares no target
 * ({@link #blockedBy}).
 */
public record MustBlockSourceEffect(UUID sourcePermanentId, PermanentPredicate targetRestriction,
                                    boolean untilEndOfCombat, PermanentSubject blocked, PermanentSubject blockers)
        implements CardEffect {

    public MustBlockSourceEffect {
        if (!(blocked instanceof PermanentSubject.Source) && !(blocked instanceof PermanentSubject.Triggering)) {
            throw new IllegalArgumentException("Blocks the source or the triggering permanent: " + blocked);
        }
        blockers = blockers == null ? Subjects.target() : blockers;
        if (!(blockers instanceof PermanentSubject.Target) && targetRestriction != null) {
            throw new IllegalArgumentException("A target restriction needs a target blocker: " + blockers);
        }
    }

    public MustBlockSourceEffect(UUID sourcePermanentId, PermanentPredicate targetRestriction,
                                 boolean untilEndOfCombat, PermanentSubject blocked) {
        this(sourcePermanentId, targetRestriction, untilEndOfCombat, blocked, Subjects.target());
    }

    public MustBlockSourceEffect(UUID sourcePermanentId, PermanentPredicate targetRestriction,
                                 boolean untilEndOfCombat) {
        this(sourcePermanentId, targetRestriction, untilEndOfCombat, Subjects.source());
    }

    public MustBlockSourceEffect(UUID sourcePermanentId) {
        this(sourcePermanentId, null, false);
    }

    public MustBlockSourceEffect(UUID sourcePermanentId, PermanentPredicate targetRestriction) {
        this(sourcePermanentId, targetRestriction, false);
    }

    /** "Target creature blocks it this turn if able", "it" the stack entry's triggering permanent. */
    public static MustBlockSourceEffect ofTriggeringPermanent() {
        return new MustBlockSourceEffect(null, null, false, Subjects.triggering());
    }

    /**
     * "That creature blocks this creature this turn if able": each creature {@code blockers} names, without targeting
     * it (a creature an earlier step chose, {@link Subjects#thisWay}), must block the source this turn if able.
     */
    public static MustBlockSourceEffect blockedBy(PermanentSubject blockers) {
        if (blockers instanceof PermanentSubject.Target) {
            throw new IllegalArgumentException("A target blocker is the default form: " + blockers);
        }
        return new MustBlockSourceEffect(null, null, false, Subjects.source(), blockers);
    }

    /**
     * Only creatures can be forced to block; the CREATURE category enforces that, and the predicate
     * preserves the creature restriction on targeted-trigger candidates (carried on the spec predicate).
     */
    @Override
    public TargetSpec targetSpec() {
        if (!(blockers instanceof PermanentSubject.Target)) {
            return TargetSpec.NONE;
        }
        PermanentPredicate restriction = targetRestriction == null
                ? new PermanentIsCreaturePredicate()
                : new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        targetRestriction));
        return TargetSpec.benign(TargetPredicates.creature(), restriction);
    }
}
