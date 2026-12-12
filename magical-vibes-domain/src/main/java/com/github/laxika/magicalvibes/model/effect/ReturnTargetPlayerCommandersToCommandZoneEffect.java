package com.github.laxika.magicalvibes.model.effect;

/**
 * Returns permanents to their owners' command zone, as one event: by default every commander the target player controls
 * (Leadership Vacuum); {@link #of} the permanents a subject names ("return it to the command zone at the beginning of
 * the next end step" of a delayed ability about the commander Hellkite Courser put onto the battlefield,
 * {@code Subjects.returnedThisResolution()}).
 *
 * @param subject the permanents returned; {@code null} for every commander the target player controls, the only form
 *                that declares a target
 */
public record ReturnTargetPlayerCommandersToCommandZoneEffect(PermanentSubject subject) implements CardEffect {

    public ReturnTargetPlayerCommandersToCommandZoneEffect {
        if (subject != null && (subject.declaresTarget() || subject.declaresPlayerTarget())) {
            throw new IllegalArgumentException("Only the target player's commanders form declares a target: "
                    + subject);
        }
    }

    /** "Return target player's commanders to the command zone." */
    public ReturnTargetPlayerCommandersToCommandZoneEffect() {
        this(null);
    }

    /** Returns the permanents {@code subject} names to the command zone. */
    public static ReturnTargetPlayerCommandersToCommandZoneEffect of(PermanentSubject subject) {
        return new ReturnTargetPlayerCommandersToCommandZoneEffect(java.util.Objects.requireNonNull(subject,
                "subject"));
    }

    @Override
    public TargetSpec targetSpec() {
        return subject == null ? TargetSpec.benign(TargetPredicates.player()) : TargetSpec.NONE;
    }
}
