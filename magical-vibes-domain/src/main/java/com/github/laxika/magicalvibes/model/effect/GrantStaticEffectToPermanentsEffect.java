package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;

import java.util.Objects;

/**
 * "[The permanents {@code subject} names] become / gain ... [for {@code duration}]": a resolution's change to the
 * characteristics or abilities of permanents. They are found once, as it resolves, a set too: a permanent that arrives
 * or starts to match later isn't affected, and one that stops matching still is (CR 611.2c). A
 * {@link TypeChangingEffect} floats on each of them as it is ("target creature becomes a Frog until end of turn"); any
 * other static effect is an ability each gains, which "loses all abilities" takes away.
 *
 * <p>A rule that changes no characteristic is {@link ApplyRuleToPermanentEffect} or
 * {@link GrantStaticEffectToPlayerEffect}, where a set covers later arrivals. A change that isn't bound to a duration but
 * perpetual is {@link PerpetuallyGrantCardCharacteristicsEffect}.
 *
 * @param staticEffect        what each permanent becomes or gains; a {@link TypeChangingEffect} is about the permanent it
 *                            is on ({@link GrantSubtypeEffect#becomes}, {@link GrantSubtypeEffect#adds},
 *                            {@link GrantCardTypeEffect#adds}, {@link GrantSupertypeEffect#adds},
 *                            {@link LoseSupertypeEffect})
 * @param subject             the permanents
 * @param duration            how long it lasts; one that tracks the source never begins once the source has left
 *                            (CR 611.2b)
 * @param whileCounterRemains the permanent has it only for as long as such a counter stays on it, ending for good with
 *                            the last one; {@code null} for no such condition
 */
public record GrantStaticEffectToPermanentsEffect(CardEffect staticEffect, PermanentSubject subject, Duration duration,
                                                  CounterType whileCounterRemains) implements CardEffect {

    public GrantStaticEffectToPermanentsEffect {
        Objects.requireNonNull(staticEffect, "staticEffect");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(duration, "duration");
        if (staticEffect instanceof TypeChangingEffect change && !change.changesItsPermanent()) {
            throw new IllegalArgumentException("The subject names the permanents, not the change: " + staticEffect);
        }
    }

    /** "[Subject] become(s) / gain(s) ..." for {@code duration}. */
    public GrantStaticEffectToPermanentsEffect(CardEffect staticEffect, PermanentSubject subject, Duration duration) {
        this(staticEffect, subject, duration, null);
    }

    /** "[Subject] become(s) / gain(s) ..." with no stated duration, until the end of the game (CR 611.2a). */
    public GrantStaticEffectToPermanentsEffect(CardEffect staticEffect, PermanentSubject subject) {
        this(staticEffect, subject, Duration.PERMANENT);
    }

    /** "[Subject] become(s) / gain(s) ... until end of turn". */
    public static GrantStaticEffectToPermanentsEffect untilEndOfTurn(CardEffect staticEffect,
                                                                     PermanentSubject subject) {
        return new GrantStaticEffectToPermanentsEffect(staticEffect, subject, Duration.UNTIL_END_OF_TURN);
    }

    /** "For as long as it has a [counter] counter on it, [subject] has ...". */
    public static GrantStaticEffectToPermanentsEffect whileCounterRemains(CardEffect staticEffect,
                                                                          PermanentSubject subject,
                                                                          CounterType counter) {
        return new GrantStaticEffectToPermanentsEffect(staticEffect, subject, Duration.PERMANENT,
                Objects.requireNonNull(counter, "counter"));
    }

    /** The target player whose permanents these are, or the target permanent: a creature when it gets a creature type. */
    @Override
    public TargetSpec targetSpec() {
        if (subject.declaresPlayerTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        if (subject.declaresTarget()) {
            TargetPredicate permanent = staticEffect instanceof GrantSubtypeEffect grant
                    && grant.subtype().isCreatureType() ? TargetPredicates.creature() : TargetPredicates.permanent();
            return TargetSpec.benign(permanent);
        }
        return subject instanceof PermanentSubject.Source
                ? new TargetSpec(null, false, null, true, 1) : TargetSpec.NONE;
    }
}
