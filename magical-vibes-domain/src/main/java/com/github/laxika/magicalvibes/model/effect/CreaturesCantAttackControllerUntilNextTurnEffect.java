package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;

/**
 * "[Attackers'] creatures can't attack [protected players] (or planeswalkers they control)" for a duration, made by a
 * resolution: each protected player found as it resolves gets a floating
 * {@link CreaturesCantAttackControllerUnlessPredicateEffect} naming the attacking player found then, read by
 * {@code AttackLegalityService} whenever attackers are declared (CR 508.1c). A player isn't kept from attacking
 * themselves.
 *
 * <p>Forms: {@code ()} "until your next turn, creatures can't attack you" (Chronomantic Escape);
 * {@code (activePlayer(), you(), false, UNTIL_END_OF_COMBAT)} "they can't attack you this combat" (Champions of Minas
 * Tirith, the else of its payment); {@code (you(), targetPlayer(), false, UNTIL_END_OF_TURN)} "you can't attack that
 * player this turn" (Call for Aid); {@code (triggeringPlayer(), you(), true, UNTIL_END_OF_TURN)} "they can't attack you
 * or planeswalkers you control this turn" (Sandswirl Wanderglyph); {@link #duringTheirNextTurn} "[they] can't attack you
 * or permanents you control during their next turn" (The Second Doctor); {@link #exceptBy} "until your next turn, you
 * can't be attacked except by creatures with flying and/or islandwalk" (Island Sanctuary); {@link #creatures} "each of
 * those creatures can't attack you", the ban on each permanent named as it resolves rather than on a player's creatures,
 * and {@link #creaturesWhileTheyHave} "each of those creatures can't attack you or planeswalkers you control for as long
 * as it has a vow counter on it" (Promise of Loyalty).
 *
 * @param attackers             whose creatures can't attack; {@code null} for every player's
 * @param protectedPlayers      who can't be attacked
 * @param protectsPlaneswalkers whether the protected players' planeswalkers can't be attacked either
 * @param duration              {@code UNTIL_YOUR_NEXT_TURN}, {@code UNTIL_END_OF_TURN} or {@code UNTIL_END_OF_COMBAT};
 *                              {@code UNTIL_END_OF_YOUR_NEXT_TURN} is "during their next turn", the attacking
 *                              player's next turn, and needs named {@code attackers}
 * @param protectsPermanents    whether every attackable permanent the protected players control can't be attacked
 *                              either ("or permanents you control")
 * @param exemption             the creatures that may still attack ("except by [creatures]"); {@code null} for none
 * @param creatures             the creatures that can't attack, each bound to the ban whoever controls it later
 *                              ("each of those creatures"); {@code null} for {@code attackers}' creatures
 * @param whileCounterRemains   "for as long as it has a [kind] counter on it": each of {@code creatures} is banned
 *                              while it has a counter of this kind, and for good once it has none (a counter put on it
 *                              again, or moved to another creature, doesn't bring the ban back; CR 611.2b); one with
 *                              none as the effect resolves isn't banned. {@code null} for the {@code duration}
 */
public record CreaturesCantAttackControllerUntilNextTurnEffect(PlayerSubject attackers, PlayerSubject protectedPlayers,
                                                               boolean protectsPlaneswalkers, Duration duration,
                                                               boolean protectsPermanents,
                                                               PermanentPredicate exemption,
                                                               PermanentSubject creatures,
                                                               CounterType whileCounterRemains)
        implements CardEffect {

    public CreaturesCantAttackControllerUntilNextTurnEffect {
        if (protectedPlayers == null) {
            throw new IllegalArgumentException("An attack ban protects someone");
        }
        if (whileCounterRemains != null ? duration != Duration.PERMANENT || creatures == null
                : duration != Duration.UNTIL_YOUR_NEXT_TURN && duration != Duration.UNTIL_END_OF_TURN
                && duration != Duration.UNTIL_END_OF_COMBAT
                && !(duration == Duration.UNTIL_END_OF_YOUR_NEXT_TURN && attackers != null)) {
            throw new IllegalArgumentException("Unsupported attack ban duration: " + duration);
        }
        if (creatures != null && (attackers != null || exemption != null || creatures.declaresTarget())) {
            throw new IllegalArgumentException("A ban on named creatures names no attacking player, exemption or "
                    + "target: " + creatures);
        }
    }

    public CreaturesCantAttackControllerUntilNextTurnEffect(PlayerSubject attackers, PlayerSubject protectedPlayers,
                                                            boolean protectsPlaneswalkers, Duration duration,
                                                            boolean protectsPermanents, PermanentPredicate exemption) {
        this(attackers, protectedPlayers, protectsPlaneswalkers, duration, protectsPermanents, exemption, null, null);
    }

    /**
     * "Each of those creatures can't attack [protected players] (or planeswalkers they control) [duration]": each
     * permanent {@code creatures} names as it resolves, whoever controls it later.
     */
    public static CreaturesCantAttackControllerUntilNextTurnEffect creatures(PermanentSubject creatures,
                                                                             PlayerSubject protectedPlayers,
                                                                             boolean protectsPlaneswalkers,
                                                                             Duration duration) {
        return new CreaturesCantAttackControllerUntilNextTurnEffect(null, protectedPlayers, protectsPlaneswalkers,
                duration, false, null, Objects.requireNonNull(creatures, "creatures"), null);
    }

    /**
     * "Each of those creatures can't attack [protected players] (or planeswalkers they control) for as long as it has a
     * [kind] counter on it" (Promise of Loyalty): {@link #creatures}, each banned while it has a counter of
     * {@code kind}.
     */
    public static CreaturesCantAttackControllerUntilNextTurnEffect creaturesWhileTheyHave(PermanentSubject creatures,
                                                                                          PlayerSubject protectedPlayers,
                                                                                          boolean protectsPlaneswalkers,
                                                                                          CounterType kind) {
        return new CreaturesCantAttackControllerUntilNextTurnEffect(null, protectedPlayers, protectsPlaneswalkers,
                Duration.PERMANENT, false, null, Objects.requireNonNull(creatures, "creatures"),
                Objects.requireNonNull(kind, "kind"));
    }

    public CreaturesCantAttackControllerUntilNextTurnEffect(PlayerSubject attackers, PlayerSubject protectedPlayers,
                                                            boolean protectsPlaneswalkers, Duration duration,
                                                            boolean protectsPermanents) {
        this(attackers, protectedPlayers, protectsPlaneswalkers, duration, protectsPermanents, null);
    }

    public CreaturesCantAttackControllerUntilNextTurnEffect(PlayerSubject attackers, PlayerSubject protectedPlayers,
                                                            boolean protectsPlaneswalkers, Duration duration) {
        this(attackers, protectedPlayers, protectsPlaneswalkers, duration, false);
    }

    /** "Until your next turn, you can't be attacked except by [creatures matching {@code exemption}]." */
    public static CreaturesCantAttackControllerUntilNextTurnEffect exceptBy(PermanentPredicate exemption) {
        return new CreaturesCantAttackControllerUntilNextTurnEffect(null, Subjects.you(), false,
                Duration.UNTIL_YOUR_NEXT_TURN, false, Objects.requireNonNull(exemption, "exemption"));
    }

    /** "[Attackers] can't attack [protected players] or permanents they control during their next turn." */
    public static CreaturesCantAttackControllerUntilNextTurnEffect duringTheirNextTurn(PlayerSubject attackers,
                                                                                       PlayerSubject protectedPlayers) {
        return new CreaturesCantAttackControllerUntilNextTurnEffect(attackers, protectedPlayers, false,
                Duration.UNTIL_END_OF_YOUR_NEXT_TURN, true);
    }

    /** Whether the ban lasts through each attacking player's own next turn ({@link #duringTheirNextTurn}). */
    public boolean duringAttackersNextTurn() {
        return duration == Duration.UNTIL_END_OF_YOUR_NEXT_TURN;
    }

    /** "Until your next turn, creatures can't attack you." */
    public CreaturesCantAttackControllerUntilNextTurnEffect() {
        this(null, Subjects.you(), false, Duration.UNTIL_YOUR_NEXT_TURN);
    }

    @Override
    public TargetSpec targetSpec() {
        return protectedPlayers.declaresTarget() || attackers != null && attackers.declaresTarget()
                ? TargetSpec.benign(TargetPredicates.player()) : TargetSpec.NONE;
    }
}
