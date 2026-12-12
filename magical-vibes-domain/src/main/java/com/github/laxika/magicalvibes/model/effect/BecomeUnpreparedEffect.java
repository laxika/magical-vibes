package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * Secrets of Strixhaven "Prepared": a permanent becomes unprepared.
 * <p>
 * On resolution, if the permanent its subject names is prepared, it loses the prepared designation and its associated
 * prepare-spell copy in exile ceases to exist. A no-op if that permanent is not prepared.
 *
 * @param subject the permanent that becomes unprepared: {@code target()}, a benign creature target ("target creature
 *                becomes unprepared", Biblioplex Tomekeeper); {@code attached()}, the enchanted creature ("tap enchanted
 *                creature. It becomes unprepared.", Infinite Coursework)
 */
public record BecomeUnpreparedEffect(PermanentSubject subject) implements CardEffect {

    public BecomeUnpreparedEffect {
        Objects.requireNonNull(subject, "subject");
    }

    /** "Target creature becomes unprepared." */
    public static BecomeUnpreparedEffect ofTarget() {
        return new BecomeUnpreparedEffect(Subjects.target());
    }

    @Override
    public TargetSpec targetSpec() {
        return subject.declaresTarget()
                ? TargetSpec.benign(TargetPredicates.creature())
                : TargetSpec.NONE;
    }
}
