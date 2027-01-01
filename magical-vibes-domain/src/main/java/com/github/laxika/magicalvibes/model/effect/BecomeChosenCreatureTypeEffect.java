package com.github.laxika.magicalvibes.model.effect;


import java.util.Objects;

/**
 * The permanents {@code subject} names (target creature, the source, the permanent the source Aura enchants, or a set
 * found as the effect resolves) become the creature type an earlier {@link ChooseSubtypeAtResolutionEffect} step of the
 * resolution chose ("choose a creature type other than Wall. Target creature becomes that type until end of turn").
 *
 * @param subject          who becomes the chosen type
 * @param retainOtherTypes whether the type is added to their other creature types rather than replacing them
 * @param duration         how long they are that type
 */
public record BecomeChosenCreatureTypeEffect(PermanentSubject subject, boolean retainOtherTypes, Duration duration)
        implements CardEffect {

    public BecomeChosenCreatureTypeEffect {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(duration, "duration");
        if (!subject.equals(Subjects.target()) && !subject.equals(Subjects.source())
                && !subject.equals(Subjects.attached()) && (!subject.isSet() || subject.declaresTarget())) {
            throw new IllegalArgumentException("Unsupported type-change subject: " + subject);
        }
    }

    /** They become the chosen type, and lose their other creature types, until end of turn. */
    public BecomeChosenCreatureTypeEffect(PermanentSubject subject) {
        this(subject, false, Duration.UNTIL_END_OF_TURN);
    }

    @Override
    public TargetSpec targetSpec() {
        return subject.declaresTarget() ? TargetSpec.benign(TargetPredicates.creature()) : TargetSpec.NONE;
    }
}
