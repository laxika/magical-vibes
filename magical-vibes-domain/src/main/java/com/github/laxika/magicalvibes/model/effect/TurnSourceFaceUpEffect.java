package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * Turns face-down permanents face up without paying a turn-face-up cost: the source, the permanent the trigger event
 * was about ({@link #ofTriggeringPermanent()}: "turn that creature face up", read as the ability resolves), the target
 * ({@link #ofTarget()}: "turn target face-down creature face up", "turn it face up if it's face down"), or the
 * permanents an earlier step of the same resolution put there ({@code Subjects.returnedThisResolution()}: "return it to
 * the battlefield face down …, then turn it face up"). One that isn't face down is left alone; one that can't be
 * turned face up stays face down (CR 101.2); a face-down instant or sorcery card is revealed and stays face down
 * (CR 701.40g, 701.58g). Its "enters" abilities don't trigger (CR 708.8).
 *
 * <p>It is a {@code StepKind.TURN_FACE_UP} step: the permanents it turned face up, so "turn this creature face up. If
 * you can't, …" is {@code ConditionalEffect(NotCondition(HappenedThisWay.turnedFaceUp()), …)} after it.
 *
 * @param subject the permanents turned face up; a target subject declares a benign creature target (the card's target
 *                filter says whether it must be face down)
 */
public record TurnSourceFaceUpEffect(PermanentSubject subject) implements CardEffect {

    public TurnSourceFaceUpEffect {
        Objects.requireNonNull(subject, "subject");
    }

    public TurnSourceFaceUpEffect() {
        this(Subjects.source());
    }

    /** "Turn that creature face up": the stack entry's triggering permanent. */
    public static TurnSourceFaceUpEffect ofTriggeringPermanent() {
        return new TurnSourceFaceUpEffect(Subjects.triggering());
    }

    /** "Turn target face-down creature face up." */
    public static TurnSourceFaceUpEffect ofTarget() {
        return new TurnSourceFaceUpEffect(Subjects.target());
    }

    @Override
    public TargetSpec targetSpec() {
        return subject.declaresTarget() ? TargetSpec.benign(TargetPredicates.creature()) : TargetSpec.NONE;
    }
}
