package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * Perpetually changes the card of each permanent {@code subject} names to an artifact creature with the supplied base
 * power and toughness and haste: "it perpetually becomes an artifact creature with base power and toughness 4/4 and
 * gains haste" after a put onto the battlefield is {@code Subjects.returnedThisResolution()} (Kavaron Consumed). The
 * handler writes a runtime card copy, so the characteristics follow the card through zone changes.
 *
 * @param power     the new base power
 * @param toughness the new base toughness
 * @param subject   the permanents that change; a target declares one
 */
public record PerpetuallyBecomeArtifactCreatureEffect(int power, int toughness, PermanentSubject subject)
        implements CardEffect {

    public PerpetuallyBecomeArtifactCreatureEffect {
        Objects.requireNonNull(subject, "subject");
    }

    @Override
    public TargetSpec targetSpec() {
        return subject.declaresTarget() ? TargetSpec.benign(TargetPredicates.permanent()) : TargetSpec.NONE;
    }
}
