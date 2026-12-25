package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "[The permanents {@code subject} names] [rule] [this turn]": a resolution's rule about permanents it names one by one
 * that gives them no ability ("target creature can't be regenerated this turn", "it can't be sacrificed this turn",
 * "this creature can't be blocked this turn except by Walls"). The static effect itself floats on each of them for
 * {@code duration} (CR 611.2a), so losing all abilities doesn't end it, and the rule's reader looks for it there beside
 * the static abilities. A choice this resolution made is written into the rule as it begins
 * ({@link PermanentFiltersFixedWhenFloatedEffect}). A quoted ability the permanent gains ("it gains 'This creature
 * can't be sacrificed'") is a grant instead ({@link GrantEffectToTargetEffect}), and a rule over a set covers
 * permanents arriving later (CR 611.2c), so a set subject is refused; "those creatures", the ones an earlier step acted
 * on, are named one by one.
 *
 * @param rule           the static effect that applies to the permanents
 * @param subject        the permanents: the target, {@link Subjects#source()}, {@link Subjects#triggering()}, or those
 *                       an earlier step of the resolution acted on
 * @param duration       how long the rule lasts
 * @param declaredTarget what the target may be when {@code subject} declares one; {@code null} when it declares none
 * @param harmful        whether the target is harmed ({@link TargetSpec#harmful()}); never without a target
 */
public record ApplyRuleToPermanentEffect(CardEffect rule, PermanentSubject subject, Duration duration,
                                         TargetPredicate declaredTarget, boolean harmful) implements CardEffect {

    public ApplyRuleToPermanentEffect {
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(duration, "duration");
        if (subject.isSet() || subject.declaresPlayerTarget()) {
            throw new IllegalArgumentException("A rule over a set isn't locked to its members (CR 611.2c): " + subject);
        }
        declaredTarget = subject.declaresTarget() ? Objects.requireNonNull(declaredTarget, "declaredTarget") : null;
        harmful = harmful && declaredTarget != null;
    }

    /** "[Subject] [rule]" for {@code duration}; a target is a creature it does no harm. */
    public ApplyRuleToPermanentEffect(CardEffect rule, PermanentSubject subject, Duration duration) {
        this(rule, subject, duration, TargetPredicates.creature(), false);
    }

    /** "[Subject] [rule] this turn"; a target is a creature. */
    public static ApplyRuleToPermanentEffect untilEndOfTurn(CardEffect rule, PermanentSubject subject) {
        return new ApplyRuleToPermanentEffect(rule, subject, Duration.UNTIL_END_OF_TURN);
    }

    /** "[Subject] [rule] this combat"; a target is a creature. */
    public static ApplyRuleToPermanentEffect untilEndOfCombat(CardEffect rule, PermanentSubject subject) {
        return new ApplyRuleToPermanentEffect(rule, subject, Duration.UNTIL_END_OF_COMBAT);
    }

    /** This effect with its target harmed by the rule ("target creature can't be regenerated this turn"). */
    public ApplyRuleToPermanentEffect asHarmful() {
        return new ApplyRuleToPermanentEffect(rule, subject, duration, declaredTarget, true);
    }

    @Override
    public TargetSpec targetSpec() {
        if (declaredTarget != null) {
            return harmful ? TargetSpec.harmful(declaredTarget) : TargetSpec.benign(declaredTarget);
        }
        return subject instanceof PermanentSubject.Source || subject instanceof PermanentSubject.Triggering
                ? new TargetSpec(null, false, null, true, 1)
                : TargetSpec.NONE;
    }
}
