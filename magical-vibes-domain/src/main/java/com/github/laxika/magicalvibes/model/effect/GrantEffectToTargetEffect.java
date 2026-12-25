package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.AbilityEffects;
import com.github.laxika.magicalvibes.model.TriggeredAbility;

import java.util.Objects;

/**
 * When resolved, grants the targeted permanent, or the permanents {@code subject} names, an ability: a floating layer-6
 * effect on each ({@code GameData.grantAbilityToPermanent}) for the stated duration, or with none stated
 * ({@link Duration#PERMANENT}, CR 611.2a). "Until end of turn" grants end in the cleanup step (CR 514.2), "until end of
 * combat" ones as the combat phase ends. A granted triggered ability names the resolving ability's source permanent as
 * its granting permanent ({@link TriggeredAbility#grantingPermanentId()}): "transform Optimus Prime" in the ability
 * Optimus Prime gives the chosen creature.
 *
 * <p>What the ability's text fixes as this resolves is written into the granted ability (CR 608.2h): "each of your
 * opponents" ({@link ProtectionFromPlayersEffect#fromEachOpponent()}), the source's chosen color or the target's colors
 * ({@link ProtectionFromColorsEffect.ColorSet}; no color, no grant), and "the player who cast [this spell]" (a
 * {@link com.github.laxika.magicalvibes.model.condition.TargetPlayerIs} naming no player), nobody for a copy.
 *
 * <p>Examples: Balduvian Shaman grants {@code Triggers.upkeep(ActivePlayer.YOU)} + {@link CumulativeUpkeepEffect}
 * indefinitely; Verdant Rebirth grants "when this dies" + {@code PutCardsIntoHandEffect(Subjects.sourceCard())}
 * {@link #untilEndOfTurn(Ability) until end of turn}.
 *
 * @param grantedAbility       the granted ability
 * @param duration             how long the grant lasts
 * @param skipIfAlreadyPresent "if it doesn't have [ability], it gains that ability" (Musician): a permanent that
 *                             already has the ability's effect gains nothing; off where each resolution adds another
 *                             instance (Bushido) and for the until-end-of-turn and until-end-of-combat grants
 * @param subject              which permanents receive the ability: {@link Subjects#target()} (the chosen target),
 *                             {@code withCreaturesSharingAColor(target())} ("target creature and each other creature
 *                             that shares a color with it gain ...", Incite Hysteria), {@link Subjects#source()} (the
 *                             source permanent), {@code returnedThisResolution()} (the permanent a put onto the
 *                             battlefield put there, Terminal Velocity), {@link Subjects#attached()} (the permanent the source Aura is attached to,
 *                             re-derived at resolution without targeting — the Genju cycle's granted "whenever this
 *                             creature deals damage" ability), or any other subject that doesn't target, found once as
 *                             the effect resolves (CR 611.2c)
 * @param declaredTarget       what the target may be when {@code subject} declares one ({@link TargetPredicates#creature()}
 *                             for "target creature gains ..."); {@code null} when it declares none
 * @param delayedTrigger       registers a delayed triggered ability about the target that lasts until end of turn
 *                             ("when it dies under your control this turn, ...", Desperate Measures), controlled by
 *                             the effect's controller, instead of granting the permanent an ability (CR 603.7c); target
 *                             only
 */
public record GrantEffectToTargetEffect(
        Ability grantedAbility,
        Duration duration,
        boolean skipIfAlreadyPresent,
        PermanentSubject subject,
        TargetPredicate declaredTarget,
        boolean delayedTrigger
) implements CardEffect {

    public GrantEffectToTargetEffect {
        Objects.requireNonNull(duration, "duration");
        Objects.requireNonNull(subject, "subject");
        declaredTarget = subject.declaresTarget() ? Objects.requireNonNull(declaredTarget, "declaredTarget") : null;
        if (delayedTrigger && (!subject.equals(Subjects.target()) || !Duration.UNTIL_END_OF_TURN.equals(duration)
                || !(grantedAbility instanceof TriggeredAbility))) {
            throw new IllegalArgumentException("Only a triggered ability about the target is registered this turn: "
                    + subject + ", " + duration);
        }
    }

    /** The grant of {@code grantedAbility} to {@code subject}; a target may be any permanent. */
    public GrantEffectToTargetEffect(Ability grantedAbility, Duration duration, boolean skipIfAlreadyPresent,
                                     PermanentSubject subject) {
        this(grantedAbility, duration, skipIfAlreadyPresent, subject, TargetPredicates.permanent(), false);
    }

    /** The indefinite grant of {@code grantedAbility} to the target permanent. */
    public GrantEffectToTargetEffect(Ability grantedAbility) {
        this(grantedAbility, Duration.PERMANENT, true);
    }

    /** The grant of {@code grantedAbility} to the target permanent. */
    public GrantEffectToTargetEffect(Ability grantedAbility, Duration duration) {
        this(grantedAbility, duration, true);
    }

    /** The grant of {@code grantedAbility} to the target permanent. */
    public GrantEffectToTargetEffect(Ability grantedAbility, Duration duration,
                                     boolean skipIfAlreadyPresent) {
        this(grantedAbility, duration, skipIfAlreadyPresent, Subjects.target());
    }

    /** "Target creature gains [ability] until end of turn." */
    public static GrantEffectToTargetEffect untilEndOfTurn(Ability grantedAbility) {
        return untilEndOfTurn(grantedAbility, Subjects.target());
    }

    /** "[Subject] gain(s) [ability] until end of turn"; a target is a creature. */
    public static GrantEffectToTargetEffect untilEndOfTurn(Ability grantedAbility, PermanentSubject subject) {
        return new GrantEffectToTargetEffect(grantedAbility, Duration.UNTIL_END_OF_TURN, false, subject,
                TargetPredicates.creature(), false);
    }

    /** "Target creature gains [ability] until end of combat." */
    public static GrantEffectToTargetEffect untilEndOfCombat(Ability grantedAbility) {
        return untilEndOfCombat(grantedAbility, Subjects.target());
    }

    /** "[Subject] gain(s) [ability] until end of combat"; a target is a creature. */
    public static GrantEffectToTargetEffect untilEndOfCombat(Ability grantedAbility, PermanentSubject subject) {
        return new GrantEffectToTargetEffect(grantedAbility, Duration.UNTIL_END_OF_COMBAT, false, subject,
                TargetPredicates.creature(), false);
    }

    /**
     * "When [the target creature] ... this turn, ...": {@code grantedAbility} as a delayed triggered ability about the
     * target creature that lasts until end of turn, not an ability the creature gains ({@link #delayedTrigger}).
     */
    public static GrantEffectToTargetEffect delayedTriggerAboutTargetThisTurn(TriggeredAbility grantedAbility) {
        return new GrantEffectToTargetEffect(grantedAbility, Duration.UNTIL_END_OF_TURN, false, Subjects.target(),
                TargetPredicates.creature(), true);
    }

    /** Indefinite grant of {@code grantedAbility} to the source permanent. */
    public static GrantEffectToTargetEffect toSourcePermanent(Ability grantedAbility) {
        return new GrantEffectToTargetEffect(grantedAbility, Duration.PERMANENT, true, Subjects.source());
    }

    /** Grant to the permanent the source Aura enchants, for the given duration (Genju cycle). */
    public static GrantEffectToTargetEffect toEnchantedPermanent(Ability grantedAbility, Duration duration) {
        return new GrantEffectToTargetEffect(grantedAbility, duration, false, Subjects.attached());
    }

    /** Grants {@code grantedAbility} to the resolving source permanent without targeting it. */
    public static GrantEffectToTargetEffect toSource(Ability grantedAbility, Duration duration) {
        return new GrantEffectToTargetEffect(grantedAbility, duration, true, Subjects.source());
    }

    /** This grant with its target allowed to be any permanent rather than {@link #declaredTarget}. */
    public GrantEffectToTargetEffect onAnyPermanent() {
        return new GrantEffectToTargetEffect(grantedAbility, duration, skipIfAlreadyPresent, subject,
                TargetPredicates.permanent(), delayedTrigger);
    }

    @Override
    public boolean resolvesAgainstAttachedPermanent() {
        return subject instanceof PermanentSubject.AttachedAndSharingCreatureType;
    }

    @Override
    public TargetSpec targetSpec() {
        return declaredTarget == null ? TargetSpec.NONE : TargetSpec.benign(declaredTarget);
    }

    /** The effect of {@link #grantedAbility}, or {@code null} when there is none. */
    public CardEffect grantedEffect() {
        return grantedAbility == null ? null : AbilityEffects.effectsOf(grantedAbility).getFirst();
    }
}
