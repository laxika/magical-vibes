package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.UUID;

/**
 * Grants {@code ability} to the permanents {@code subject} names. {@code grantedFor}, when set, is the player a resolving
 * grant binds as the ability's granting player ({@link ActivatedAbility#withGrantingPlayer}), named as the grant
 * resolves: an ability {@linkplain ActivatedAbility#withActivatableOnlyByGrantingPlayer() only its granting player may
 * activate} is then activatable by that player rather than by the grant's controller ("that player pays the ransom":
 * {@code Subjects.controllerOf(Subjects.target())} before control of the target changes). {@code null} binds the
 * grant's controller.
 */
public record GrantActivatedAbilityEffect(
        ActivatedAbility ability,
        PermanentSubject subject,
        PermanentPredicate filter,
        Duration duration,
        UUID expirationCardId,
        PlayerSubject grantedFor,
        CardEffect sameAbilityEarlierPart
) implements SameAbilityPart {

    public GrantActivatedAbilityEffect(ActivatedAbility ability, PermanentSubject subject, PermanentPredicate filter,
                                       Duration duration, UUID expirationCardId, PlayerSubject grantedFor) {
        this(ability, subject, filter, duration, expirationCardId, grantedFor, null);
    }

    public GrantActivatedAbilityEffect(ActivatedAbility ability, PermanentSubject subject,
                                       PermanentPredicate filter, Duration duration, UUID expirationCardId) {
        this(ability, subject, filter, duration, expirationCardId, null);
    }

    /** Continuous (static) grant — existing behavior. */
    public GrantActivatedAbilityEffect(ActivatedAbility ability, PermanentSubject subject) {
        this(ability, subject, null, Duration.STATIC, null);
    }

    /** Continuous (static) grant with filter — existing behavior. */
    public GrantActivatedAbilityEffect(ActivatedAbility ability, PermanentSubject subject, PermanentPredicate filter) {
        this(ability, subject, filter, Duration.STATIC, null);
    }

    public GrantActivatedAbilityEffect(ActivatedAbility ability, PermanentSubject subject,
                                       PermanentPredicate filter, Duration duration) {
        this(ability, subject, filter, duration, null);
    }

    /** This grant binding {@code player}, as it resolves, as the granted ability's granting player. */
    public GrantActivatedAbilityEffect grantedFor(PlayerSubject player) {
        return new GrantActivatedAbilityEffect(ability, subject, filter, duration, expirationCardId, player,
                sameAbilityEarlierPart);
    }

    /**
     * This static grant as a later part of the same ability as {@code earlierPart} (see {@link SameAbilityPart}): a
     * station band's or a celebration ability's other abilities.
     */
    public GrantActivatedAbilityEffect partOfSameAbilityAs(CardEffect earlierPart) {
        return new GrantActivatedAbilityEffect(ability, subject, filter, duration, expirationCardId, grantedFor,
                earlierPart);
    }

    /** TARGET subject grants the ability to the spell/ability's target permanent (e.g. Banishing Knack). */
    @Override
    public TargetSpec targetSpec() {
        return subject instanceof PermanentSubject.Target
                ? TargetSpec.benign(TargetPredicates.permanent())
                : TargetSpec.NONE;
    }

    /**
     * The ENCHANTED_PERMANENT subject grants the ability to the Aura's attached permanent, so an
     * activation whose source is that Aura captures the attached permanent at activation time.
     */
    @Override
    public boolean resolvesAgainstAttachedPermanent() {
        return Subjects.attached().equals(subject);
    }
}
