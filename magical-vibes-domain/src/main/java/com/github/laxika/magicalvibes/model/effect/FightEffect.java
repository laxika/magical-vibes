package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;

/**
 * The fight verb (CR 701.14a): the creature {@code fighter} names fights the creature {@code opponent} names, each
 * dealing damage equal to its power to the other. If either is no longer on the battlefield or no longer a creature,
 * neither fights or deals damage (CR 701.14b); a creature that fights itself deals damage to itself twice (CR 701.14c).
 * The fight goes through the engine's {@code FightSupport}, which records both as having fought.
 *
 * <p>Fighter forms: {@code source()} ("this creature fights target creature"), {@code triggeringOrSource()} ("that
 * creature fights target creature" of an entry trigger, the source when it entered itself), {@code attachedCreature()}
 * ("enchanted / equipped creature fights target creature", the host as the departed source last had it, CR 608.2h),
 * {@code returnedThisResolution()} ("return target creature card ... When you do, it fights ...": the permanent the
 * resolution that made the reflexive ability returned). The opponent is the effect's target ({@link #fightsTarget}).
 *
 * <p>With {@code fights} false it is not a fight but the older wording "it deals damage equal to its power to target
 * creature. That creature deals damage equal to its power to it" ({@link #dealingPowerDamageToEachOther}): no fought
 * event, and a fighter that left the battlefield ({@code source()}) still deals its damage as it last existed (CR
 * 608.2h) and takes none.
 *
 * @param fighter        the creature that fights
 * @param opponent       the creature it fights
 * @param declaredTarget the target the effect declares ({@code target()}'s restriction), or {@link TargetSpec#NONE}
 * @param optionalTarget "up to one target creature": the target may be omitted
 * @param fights         {@code false} for the mutual power damage that is no fight
 */
public record FightEffect(PermanentSubject fighter, PermanentSubject opponent, TargetSpec declaredTarget,
                          boolean optionalTarget, boolean fights) implements CardEffect {

    public FightEffect {
        Objects.requireNonNull(fighter, "fighter");
        Objects.requireNonNull(opponent, "opponent");
        Objects.requireNonNull(declaredTarget, "declaredTarget");
        if (opponent.declaresTarget() && declaredTarget.declaredTarget() == null) {
            throw new IllegalArgumentException("A target opponent needs the target it declares");
        }
        if (!fights && !(fighter instanceof PermanentSubject.Source)) {
            throw new IllegalArgumentException("Only the source deals power damage back and forth: " + fighter);
        }
    }

    /** "[fighter] fights target creature": the card's target filter restricts the target further. */
    public static FightEffect fightsTarget(PermanentSubject fighter) {
        return fightsTarget(fighter, null);
    }

    /** "[fighter] fights target creature [matching {@code predicate}]". */
    public static FightEffect fightsTarget(PermanentSubject fighter, PermanentPredicate predicate) {
        return new FightEffect(fighter, Subjects.target(),
                TargetSpec.harmful(TargetPredicates.creature(), predicate), false, true);
    }

    /**
     * "This creature deals damage equal to its power to target creature. That creature deals damage equal to its power
     * to it": no fight.
     */
    public static FightEffect dealingPowerDamageToEachOther() {
        return new FightEffect(Subjects.source(), Subjects.target(), TargetSpec.harmful(TargetPredicates.creature()),
                false, false);
    }

    /** "... fights up to one target creature": the target may be omitted. */
    public FightEffect upToOne() {
        return new FightEffect(fighter, opponent, declaredTarget, true, fights);
    }

    /** "... fights target creature [...] chosen at random" (Scab-Clan Giant), picked as the ability goes on the stack. */
    public FightEffect atRandom() {
        return new FightEffect(fighter, opponent, declaredTarget.atRandom(), optionalTarget, fights);
    }

    @Override
    public boolean hasOptionalTarget() {
        return optionalTarget;
    }

    @Override
    public TargetSpec targetSpec() {
        return declaredTarget;
    }
}
