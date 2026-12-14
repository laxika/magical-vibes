package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.UUID;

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
 * floating effect on a permanent with no subject, it binds that creature (Illusionist's Gambit); on a player with a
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
 *                               Carnage): a creature it binds that can attack a player other than "you" — the
 *                               static ability's controller, or the floating rule's — has to attack one of those
 *                               players, not "you" or a planeswalker or battle; one that can't attacks anything. The
 *                               same requirement as goad's, without the goaded designation (CR 701.15b); only a set
 *                               ({@code subject}) carries it
 */
public record MustAttackEffect(PermanentSubject subject, PermanentPredicate filter, UUID requiredAttackTargetId,
                               boolean playerOtherThanYouIfAble)
        implements CardEffect {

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
}
