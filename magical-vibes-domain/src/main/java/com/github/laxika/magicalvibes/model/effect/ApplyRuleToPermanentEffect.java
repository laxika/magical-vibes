package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "[The permanents {@code subject} names] [rule] [this turn]": a resolution's rule about permanents it names one by one
 * that gives them no ability ("target creature can't be regenerated this turn", "it can't be sacrificed this turn",
 * "this creature can't be blocked this turn except by Walls"). The static effect itself floats on each of them for
 * {@code duration} (CR 611.2a), so losing all abilities doesn't end it, and the rule's reader looks for it there beside
 * the static abilities. A choice this resolution made is written into the rule as it begins
 * ({@link PermanentFiltersFixedWhenFloatedEffect}). A quoted ability the permanent gains ("it gains 'This creature
 * can't be sacrificed'") is a grant instead ({@link GrantEffectToTargetEffect}). "Those creatures", the ones an earlier
 * step acted on, are named one by one. A rule over a set covers permanents arriving later (CR 611.2c), so a set subject
 * is refused unless {@code lockedIn}; {@link GrantStaticEffectToPlayerEffect} floats such a rule, the set in its payload.
 * Only what can target the permanents ({@link TargetingRestrictionEffect}: "creatures you control can't be the targets
 * of blue or black spells this turn") is a rule of the set here, applied with the abilities to whatever is in it.
 *
 * @param rule           the static effect that applies to the permanents
 * @param subject        the permanents: the target, {@link Subjects#source()}, {@link Subjects#triggering()}, those
 *                       an earlier step of the resolution acted on, or the set a targeting restriction protects
 * @param duration       how long the rule lasts
 * @param declaredTarget what the target may be when {@code subject} declares one; {@code null} when it declares none
 * @param harmful        whether the target is harmed ({@link TargetSpec#harmful()}); never without a target
 * @param lockedIn       {@code true} for the permanents a set names as the effect resolves and no others. CR 611.2c
 *                       has a rule reach later arrivals, so this is only for a card whose text or own ruling says the
 *                       set is fixed: Suicidal Charge ("those creatures") and the overloaded Chemister's Trick (its
 *                       2012-10-01 ruling: a creature that enters later in the turn isn't affected)
 */
public record ApplyRuleToPermanentEffect(CardEffect rule, PermanentSubject subject, Duration duration,
                                         TargetPredicate declaredTarget, boolean harmful, boolean lockedIn)
        implements CardEffect {

    public ApplyRuleToPermanentEffect {
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(duration, "duration");
        boolean ruleOfSet = rule instanceof TargetingRestrictionEffect
                && subject instanceof PermanentSubject.ControlledBy && !lockedIn;
        if (subject.isSet() != lockedIn && !ruleOfSet || subject.declaresPlayerTarget()) {
            throw new IllegalArgumentException("A rule over a set isn't locked to its members (CR 611.2c) unless the "
                    + "card says so: " + subject);
        }
        declaredTarget = subject.declaresTarget() ? Objects.requireNonNull(declaredTarget, "declaredTarget") : null;
        harmful = harmful && declaredTarget != null;
    }

    /** "[Subject] [rule]" for {@code duration}, the subject naming its permanents one by one. */
    public ApplyRuleToPermanentEffect(CardEffect rule, PermanentSubject subject, Duration duration,
                                      TargetPredicate declaredTarget, boolean harmful) {
        this(rule, subject, duration, declaredTarget, harmful, false);
    }

    /**
     * "[Subject] [rule]" for {@code duration}; a target is a creature it does no harm, and the player it must attack
     * another target when the rule names one ("target creature attacks target opponent this turn if able").
     */
    public ApplyRuleToPermanentEffect(CardEffect rule, PermanentSubject subject, Duration duration) {
        this(rule, subject, duration, rule instanceof MustAttackEffect attack && attack.attackedPlayer() != null
                && attack.attackedPlayer().declaresTarget()
                ? TargetPredicates.playerOrPermanent() : TargetPredicates.creature(), false);
    }

    /** "[Subject] [rule] this turn"; a target is a creature. */
    public static ApplyRuleToPermanentEffect untilEndOfTurn(CardEffect rule, PermanentSubject subject) {
        return new ApplyRuleToPermanentEffect(rule, subject, Duration.UNTIL_END_OF_TURN);
    }

    /** "[Subject] [rule] this combat"; a target is a creature. */
    public static ApplyRuleToPermanentEffect untilEndOfCombat(CardEffect rule, PermanentSubject subject) {
        return new ApplyRuleToPermanentEffect(rule, subject, Duration.UNTIL_END_OF_COMBAT);
    }

    /** "[Rule] this turn" for exactly the permanents {@code set} names as this resolves (see {@code lockedIn}). */
    public static ApplyRuleToPermanentEffect lockedInUntilEndOfTurn(CardEffect rule, PermanentSubject set) {
        return new ApplyRuleToPermanentEffect(rule, set, Duration.UNTIL_END_OF_TURN, null, false, true);
    }

    /** This effect with its target harmed by the rule ("target creature can't be regenerated this turn"). */
    public ApplyRuleToPermanentEffect asHarmful() {
        return new ApplyRuleToPermanentEffect(rule, subject, duration, declaredTarget, true, lockedIn);
    }

    @Override
    public TargetSpec targetSpec() {
        if (declaredTarget != null) {
            return harmful ? TargetSpec.harmful(declaredTarget) : TargetSpec.benign(declaredTarget);
        }
        return subject instanceof PermanentSubject.Source || subject instanceof PermanentSubject.Triggering
                || resolvesAgainstAttachedPermanent()
                ? new TargetSpec(null, false, null, true, 1)
                : TargetSpec.NONE;
    }

    @Override
    public boolean resolvesAgainstAttachedPermanent() {
        return Subjects.attachedCreature().equals(subject);
    }
}
