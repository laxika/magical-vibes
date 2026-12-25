package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * Creature(s) must attack each combat if able (CR 508.1d): a static ability, or a floating rule a resolved spell or
 * ability left in force. Per CR 508.1d the controller is not required to pay any attack costs (e.g. Ghostly Prison
 * tax) even if this effect is present.
 *
 * <p>Printed on a creature or an Aura with no subject, it is the creature's own requirement ("this creature attacks
 * each combat if able", "enchanted creature attacks each combat if able"). With a subject it names a set of creatures,
 * judged live as each combat's attackers are declared, so a creature that enters or starts matching later is bound
 * too: {@link Subjects#creaturesYouControl()} (Hellraiser Goblin), {@link Subjects#creaturesYourOpponentsControl()}
 * (Fumiko the Lowblood), {@link Subjects#allCreatures()} (Grand Melee), {@link Subjects#creaturesEnchantedPlayerControls()}
 * (Curse of the Nightly Hunt), each narrowable by a filter ("Goblin creatures", Goblin Assault). As a
 * floating effect on a permanent with no subject, it binds that creature ("target creature attacks this turn if able",
 * Incite; {@link ApplyRuleToPermanentEffect}); on a player with a
 * subject, the set is judged from the floating effect's controller (Bident of Thassa's "creatures your opponents
 * control attack this turn if able", a taunt's "creatures that player controls attack you").
 *
 * @param subject                the creatures that must attack; {@code null} for the creature carrying this effect
 * @param filter                 narrows {@code subject}, judged by the attack rules with the full source context
 *                               (source card, controller, permanent), so a floating rule can carry a resolving
 *                               effect's matcher; {@code null} for none
 * <p>"Until your next turn, creatures your opponents control attack each combat if able" is this rule floated on its
 * controller by {@link GrantStaticEffectToPlayerEffect#untilYourNextTurn} (The Akroan War); a rule about a set, not
 * a locked set of creatures, so it binds creatures that enter later (CR 611.2c).
 *
 * @param requiredAttackTargetId the player or planeswalker they must attack, or {@code null} for any legal target;
 *                               a requirement whose named target the creature can't attack is not counted
 * @param playerOtherThanYouIfAble "... and attack a player other than you if able" (Kardur, Doomscourge; Maximum
 *                               Carnage): a second requirement (CR 508.1d) of each creature it binds, to attack
 *                               a player other than "you" — the static ability's controller, or the floating
 *                               rule's — left out for one that can attack no such player. The same requirement as
 *                               goad's, without the goaded designation (CR 701.15b); only a set ({@code subject})
 *                               carries it
 * @param attackedPlayer         on a card, the player they must attack, not that player's planeswalkers
 *                               ({@link #attacking(PlayerSubject)}: "attacks you", "attacks target opponent this turn if
 *                               able"); found as a resolution floats the rule, which then has the player's id as
 *                               {@code requiredAttackTargetId} (with none found, nothing is required);
 *                               {@code null} otherwise
 * @param attackedPermanent      as {@code attackedPlayer}, the planeswalker they must attack
 *                               ({@link #attacking(PermanentSubject)}: "attack Gideon Jura if able")
 */
public record MustAttackEffect(PermanentSubject subject, PermanentPredicate filter, UUID requiredAttackTargetId,
                               boolean playerOtherThanYouIfAble, PlayerSubject attackedPlayer,
                               PermanentSubject attackedPermanent)
        implements PlayersFixedWhenFloatedEffect, PermanentFiltersFixedWhenFloatedEffect {

    public MustAttackEffect {
        if (subject == null && filter != null) {
            throw new IllegalArgumentException("A filter narrows a subject; the creature's own requirement has none");
        }
        if (subject == null && playerOtherThanYouIfAble) {
            throw new IllegalArgumentException("Only a set's requirement names a player other than its controller");
        }
        if (requiredAttackTargetId != null && playerOtherThanYouIfAble) {
            throw new IllegalArgumentException("A requirement names one target or a player other than you, not both");
        }
        if ((requiredAttackTargetId != null || playerOtherThanYouIfAble ? 1 : 0) + (attackedPlayer != null ? 1 : 0)
                + (attackedPermanent != null ? 1 : 0) > 1) {
            throw new IllegalArgumentException("A requirement names one attack target");
        }
    }

    /** A requirement on {@code subject} whose attack target, if any, is already found. */
    public MustAttackEffect(PermanentSubject subject, PermanentPredicate filter, UUID requiredAttackTargetId,
                            boolean playerOtherThanYouIfAble) {
        this(subject, filter, requiredAttackTargetId, playerOtherThanYouIfAble, null, null);
    }

    /** The creatures {@code subject} names that match {@code filter} must attack {@code requiredAttackTargetId}. */
    public MustAttackEffect(PermanentSubject subject, PermanentPredicate filter, UUID requiredAttackTargetId) {
        this(subject, filter, requiredAttackTargetId, false);
    }

    /** Self-targeting: the creature carrying this effect must attack. */
    public MustAttackEffect() {
        this(null, null, null);
    }

    /** The creatures {@code subject} names must attack, any legal target. */
    public MustAttackEffect(PermanentSubject subject) {
        this(subject, null, null);
    }

    /** The creatures {@code subject} names that match {@code filter} must attack, any legal target. */
    public MustAttackEffect(PermanentSubject subject, PermanentPredicate filter) {
        this(subject, filter, null);
    }

    /** This requirement, "and attack a player other than you if able". */
    public MustAttackEffect attackingAPlayerOtherThanYouIfAble() {
        return new MustAttackEffect(subject, filter, requiredAttackTargetId, true);
    }

    /** The creature carrying this effect must attack the player or planeswalker {@code attackTargetId}. */
    public static MustAttackEffect target(UUID attackTargetId) {
        return new MustAttackEffect(null, null, attackTargetId);
    }

    /** This requirement, attacking the player {@code player} names as the rule is floated (Alluring Siren's "you"). */
    public MustAttackEffect attacking(PlayerSubject player) {
        return new MustAttackEffect(subject, filter, null, false, Objects.requireNonNull(player, "player"), null);
    }

    /** This requirement, attacking the planeswalker {@code permanent} names as the rule is floated (Gideon Jura). */
    public MustAttackEffect attacking(PermanentSubject permanent) {
        return new MustAttackEffect(subject, filter, null, false, null, Objects.requireNonNull(permanent, "permanent"));
    }

    /** This requirement with the attack target it names found: {@code attackTargetId}. */
    public MustAttackEffect withAttackTarget(UUID attackTargetId) {
        return new MustAttackEffect(subject, filter, attackTargetId);
    }

    /** The players whose creatures must attack; the one to attack is found apart ({@link #withAttackTarget}). */
    @Override
    public MustAttackEffect withPlayersFixed(UnaryOperator<PlayerSubject> fix) {
        return subject instanceof PermanentSubject.ControlledBy(PlayerSubject players, PermanentPredicate which)
                ? withSubject(new PermanentSubject.ControlledBy(fix.apply(players), which), filter) : this;
    }

    @Override
    public MustAttackEffect withFiltersFixed(UnaryOperator<PermanentPredicate> fix) {
        PermanentPredicate fixed = filter == null ? null : fix.apply(filter);
        return subject instanceof PermanentSubject.ControlledBy(PlayerSubject players, PermanentPredicate which)
                ? withSubject(new PermanentSubject.ControlledBy(players, fix.apply(which)), fixed)
                : withSubject(subject, fixed);
    }

    private MustAttackEffect withSubject(PermanentSubject newSubject, PermanentPredicate newFilter) {
        return new MustAttackEffect(newSubject, newFilter, requiredAttackTargetId, playerOtherThanYouIfAble,
                attackedPlayer, attackedPermanent);
    }
}
