package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import java.util.Objects;

/**
 * Gains control of target permanent, or of the permanents {@link #subject()} names, for the given
 * {@link Duration}.
 *
 * <p>The card's own target filter handles type restrictions (e.g. creature-only for
 * Threaten, artifact-only for Metallic Mastery, Vampire-only for Olivia Voldaren).
 * Haste/untap riders (Act of Treason pattern) are composed as separate effects on the
 * card, not baked into this effect.
 *
 * <p>A {@link com.github.laxika.magicalvibes.model.StepKind#GAIN_CONTROL} step: its amount counts the permanents whose
 * controller it changed ("draw a card for each one they gained control of this way", "when you do"), its objects are
 * every permanent the gainer now holds under it ("untap those creatures", "they gain haste", one they already controlled
 * too: Mob Rule's ruling). A subject naming several permanents ("gain control of all creatures",
 * {@code narrowed(allPermanents(), filter)}, {@code controlledBy(targetPlayer(), filter)}) changes their control as one
 * simultaneous event.
 *
 * @param duration           how long control is retained; one anchored on another permanent
 *                           ({@link Duration#tracking}) follows that permanent ("for as long as that Aura is attached
 *                           to it", Eriette, the Beguiler) and does nothing if it no longer holds as the effect
 *                           begins (CR 611.2b)
 * @param grantedSubtype     if non-null, this subtype is permanently added to the stolen
 *                           permanent (e.g. Captivating Vampire's "It becomes a Vampire in
 *                           addition to its other types"). Only applied for {@code PERMANENT}
 *                           duration, the only duration any card grants a subtype with.
 * @param tapWhenControlLost when true, the stolen permanent is tapped when the temporary control
 *                           effect expires and it reverts to its owner (Magus of the Unseen's
 *                           "When you lose control of the artifact, tap it"). Only meaningful for
 *                           {@code END_OF_TURN} duration.
 * @param targetPredicate optional additional restriction on the target permanent
 * @param maintainTargetPredicate when true, {@code targetPredicate} is also the "for as long as" condition: control is
 *                           gained only of a permanent that matches it as the effect begins, and ends for good once
 *                           it stops matching (CR 611.2b; Old Man of the Sea's power check, Shield Broker's shield
 *                           counter, Kaya, Ghost Haunter's "for as long as it remains haunted")
 * @param subject            {@code target()}, the declared target, or permanents that are no target: {@code triggering()}
 *                           (Treasure Nabber's "gain control of that artifact"), the ones an earlier step chose
 *                           ("choose a creature at random. You gain control of that creature"), a set ("all Dragons",
 *                           "all creatures target opponent controls", whose player is then the effect's target)
 * @param gainer             who gains control: {@code null} for the effect's controller ("gain control of"), or the
 *                           player it names ("target player gains control of up to three target creatures until end
 *                           of turn", "target opponent gains control of all other permanents you control", "target
 *                           opponent chosen at random gains control of this enchantment" with
 *                           {@code targetPlayerChosenAtRandom()}, "an opponent may gain control of a creature you
 *                           control of their choice for as long as this creature remains on the battlefield" with
 *                           {@code acceptedPlayers()}), or {@code itsChooser()} over {@code thisWay(CHOOSE)} for
 *                           "each player gains control of the creature they chose" (each permanent to the player who
 *                           chose it, all in one control change); another player gains control only permanently,
 *                           until end of turn or while the source remains on the battlefield, with no rider
 * @param maxTotalManaValue  the most mana value the targets may have together ("up to two target creatures with total
 *                           mana value 6 or less"), or {@link #NO_MANA_VALUE_LIMIT}
 */
public record GainControlOfTargetEffect(Duration duration, CardSubtype grantedSubtype,
                                        boolean tapWhenControlLost,
                                        PermanentPredicate targetPredicate, boolean opponentChoosesTarget,
                                        boolean maintainTargetPredicate, PermanentSubject subject,
                                        PlayerSubject gainer, int maxTotalManaValue)
        implements ControlStealingEffect, AggregateManaValueTargetEffect {

    /** A {@link #maxTotalManaValue()} that limits nothing. */
    public static final int NO_MANA_VALUE_LIMIT = Integer.MAX_VALUE;

    public GainControlOfTargetEffect {
        Objects.requireNonNull(subject, "subject");
        if (!(subject instanceof PermanentSubject.Target) && subject.declaresTarget()) {
            throw new IllegalArgumentException("Control is gained of the target or of no target: " + subject);
        }
        if (gainer != null && !(gainer instanceof PlayerSubject.You)
                && (!(Duration.PERMANENT.equals(duration) || Duration.UNTIL_END_OF_TURN.equals(duration)
                        || Duration.WHILE_SOURCE_REMAINS.equals(duration))
                        || grantedSubtype != null || tapWhenControlLost || opponentChoosesTarget)) {
            throw new IllegalArgumentException("Another player gains control permanently, until end of turn or "
                    + "while the source remains: " + gainer + " " + duration);
        }
        if (gainer instanceof PlayerSubject.ItsChooser && !(subject instanceof PermanentSubject.ThisWay)) {
            throw new IllegalArgumentException("Each chooser gains control of what they chose this way: " + subject);
        }
        if (maxTotalManaValue != NO_MANA_VALUE_LIMIT && !(subject instanceof PermanentSubject.Target)) {
            throw new IllegalArgumentException("Only targets have a total mana value limit: " + subject);
        }
    }

    public GainControlOfTargetEffect(Duration duration, CardSubtype grantedSubtype,
                                     boolean tapWhenControlLost, PermanentPredicate targetPredicate,
                                     boolean opponentChoosesTarget, boolean maintainTargetPredicate,
                                     PermanentSubject subject) {
        this(duration, grantedSubtype, tapWhenControlLost, targetPredicate, opponentChoosesTarget,
                maintainTargetPredicate, subject, null, NO_MANA_VALUE_LIMIT);
    }

    public GainControlOfTargetEffect(Duration duration, CardSubtype grantedSubtype,
                                     boolean tapWhenControlLost, PermanentPredicate targetPredicate,
                                     boolean opponentChoosesTarget, boolean maintainTargetPredicate) {
        this(duration, grantedSubtype, tapWhenControlLost, targetPredicate, opponentChoosesTarget,
                maintainTargetPredicate, Subjects.target());
    }

    /** "Gain control of that permanent" for the given duration: the trigger event's permanent, no target. */
    public static GainControlOfTargetEffect ofTriggeringPermanent(Duration duration) {
        return of(Subjects.triggering(), duration);
    }

    /** Control of the permanents {@code subject} names, none of them targeted. */
    public static GainControlOfTargetEffect of(PermanentSubject subject, Duration duration) {
        return new GainControlOfTargetEffect(duration, null, false, null, false, false, subject);
    }

    public GainControlOfTargetEffect(Duration duration) {
        this(duration, null, false, null, false, false);
    }

    public GainControlOfTargetEffect(Duration duration, CardSubtype grantedSubtype) {
        this(duration, grantedSubtype, false, null, false, false);
    }

    public GainControlOfTargetEffect(Duration duration, boolean tapWhenControlLost) {
        this(duration, null, tapWhenControlLost, null, false, false);
    }

    /** Control for the given duration, with an additional target restriction. */
    public static GainControlOfTargetEffect withTargetPredicate(Duration duration,
                                                                PermanentPredicate targetPredicate) {
        return new GainControlOfTargetEffect(duration, null, false, targetPredicate, false, false);
    }

    /** Control while the source remains tapped and the target continues to match the predicate. */
    public static GainControlOfTargetEffect whileSourceRemainsTappedAndTargetMatches(
            PermanentPredicate targetPredicate) {
        return new GainControlOfTargetEffect(Duration.WHILE_SOURCE_REMAINS_TAPPED,
                null, false, targetPredicate, false, true);
    }

    /**
     * "Gain control of [subject] for as long as it [matches]", with no other duration: Shield Broker's "for as long as
     * it has a shield counter on it" over {@code targetDeclaredElsewhere()}, Kaya's emblem's "target haunted creature for
     * as long as it remains haunted" over {@code target()} (the predicate then also restricts the target).
     */
    public static GainControlOfTargetEffect whileMatches(PermanentSubject subject, PermanentPredicate maintained) {
        return new GainControlOfTargetEffect(Duration.PERMANENT, null, false,
                Objects.requireNonNull(maintained, "maintained"), false, true, subject);
    }

    /** Control of a creature chosen by an opponent who was chosen by the spell's controller. */
    public static GainControlOfTargetEffect opponentChosenTarget(Duration duration) {
        return new GainControlOfTargetEffect(duration, null, false, null, true, false);
    }

    /** The same control change, to {@code player} instead of the effect's controller. */
    public GainControlOfTargetEffect gainedBy(PlayerSubject player) {
        return new GainControlOfTargetEffect(duration, grantedSubtype, tapWhenControlLost, targetPredicate,
                opponentChoosesTarget, maintainTargetPredicate, subject, Objects.requireNonNull(player, "player"),
                maxTotalManaValue);
    }

    /** The same control change, of targets with total mana value {@code maximum} or less. */
    public GainControlOfTargetEffect withinTotalManaValue(int maximum) {
        return new GainControlOfTargetEffect(duration, grantedSubtype, tapWhenControlLost, targetPredicate,
                opponentChoosesTarget, maintainTargetPredicate, subject, gainer, maximum);
    }

    @Override
    public boolean hasAggregateManaValueLimit() {
        return maxTotalManaValue != NO_MANA_VALUE_LIMIT;
    }

    /** Who gains control. */
    public PlayerSubject gainingPlayer() {
        return gainer == null ? Subjects.you() : gainer;
    }

    /** The duration of the steal; {@code null} when another player than the controller gains control (no steal). */
    @Override
    public Duration controlDuration() {
        return gainingPlayer() instanceof PlayerSubject.You ? duration : null;
    }

    /**
     * The permanent target, else the player whose permanents the subject names ("all lands target player controls"),
     * else the player target the gainer declares ("target opponent gains control of …").
     */
    @Override
    public TargetSpec targetSpec() {
        if (subject instanceof PermanentSubject.Target) {
            return TargetSpec.benign(TargetPredicates.permanent(), targetPredicate);
        }
        if (subject.declaresPlayerTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        if (gainer == null || !gainer.declaresTarget()) {
            return TargetSpec.NONE;
        }
        TargetSpec spec = TargetSpec.benign(TargetPredicates.player());
        return gainer.targetChosenAtRandom() ? spec.atRandom() : spec;
    }
}
