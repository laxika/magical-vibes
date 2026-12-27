package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;

/**
 * The permanent {@code permanent} names matches {@code filter}, judged as the condition is checked: "then if it has no
 * task counters on it, destroy Heliod's Punishment" is
 * {@code new PermanentMatches(Subjects.granter(), new PermanentNotPredicate(new PermanentHasCountersPredicate(TASK)))}.
 * The subject is resolved as the resolving effect would resolve it; a permanent that has left the battlefield is
 * judged as it last existed there (CR 608.2h). Not met when the subject names no permanent; when it names several,
 * each must match. A subject that reads a stack entry is judged only where the condition has one (an effect's "if" as
 * it resolves).
 */
public record PermanentMatches(PermanentSubject permanent, PermanentPredicate filter) implements CombinedCondition {

    public PermanentMatches {
        Objects.requireNonNull(permanent, "permanent");
        Objects.requireNonNull(filter, "filter");
        if (permanent.declaresTarget()) {
            throw new IllegalArgumentException("A target's condition is TargetPermanentMatches: " + permanent);
        }
    }

    @Override
    public String conditionName() {
        return "that permanent matches " + filter;
    }

    @Override
    public String conditionNotMetReason() {
        return "that permanent does not match " + filter;
    }
}
