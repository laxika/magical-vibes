package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;
import java.util.Set;

/**
 * "[For a duration], if [sources] would deal [combat] damage to [recipients], it deals [double / triple] that damage to
 * that permanent or player instead": a replacement effect (CR 614.1a) a resolved spell or ability floats for
 * {@code duration}. It modifies the rules of the game, not an object's abilities, so it doesn't end when a source loses
 * its abilities (CR 611.2c). Each floating copy is its own replacement effect, ordered by the damaged player or the
 * damaged permanent's controller (CR 616.1).
 *
 * <p>Targeted sources ({@link Subjects#target()}) are fixed as it resolves: the float names each target permanent
 * ("target permanent", Overblaze; "target creature", Jeska, Thrice Reborn). Any other sources are
 * {@link PermanentSubject.ControlledBy} sets judged as the damage is dealt, so a creature that enters or becomes a
 * creature later is among them ("a creature", Blind Fury). "You" in {@code sources} and in the recipients is the
 * controller of the spell or ability that made the effect: "one of your opponents" stays that player's opponents
 * whoever controls the source.
 *
 * @param sources      the permanents whose damage is multiplied
 * @param toPlayers    the players whose damage is multiplied, or {@code null} for none
 * @param toPermanents the permanents whose damage is multiplied, a {@link PermanentSubject.ControlledBy}, or
 *                     {@code null} for none
 * @param combatOnly   only combat damage is multiplied
 * @param multiplier   what the damage is multiplied by; 2 is a doubling (Maro's Gone Nuts upgrades it)
 * @param duration     how long it lasts: until end of turn or until your next turn
 */
public record MultiplyDamageFromSourcesEffect(PermanentSubject sources, PlayerSubject toPlayers,
                                              PermanentSubject toPermanents, boolean combatOnly, int multiplier,
                                              Duration duration)
        implements CardEffect, DoublingEffect {

    private static final Set<Duration> DURATIONS = Set.of(Duration.UNTIL_END_OF_TURN, Duration.UNTIL_YOUR_NEXT_TURN);

    public MultiplyDamageFromSourcesEffect {
        Objects.requireNonNull(sources, "sources");
        if (!(sources instanceof PermanentSubject.Target) && !(sources instanceof PermanentSubject.ControlledBy)) {
            throw new IllegalArgumentException("Unsupported damage sources: " + sources);
        }
        if (toPlayers == null && toPermanents == null) {
            throw new IllegalArgumentException("No damage recipients");
        }
        if (toPlayers != null && toPlayers.needsStackEntry()) {
            throw new IllegalArgumentException("Recipients are judged without the stack entry: " + toPlayers);
        }
        if (toPermanents != null && !(toPermanents instanceof PermanentSubject.ControlledBy)) {
            throw new IllegalArgumentException("Unsupported damaged permanents: " + toPermanents);
        }
        if (multiplier < 2) {
            throw new IllegalArgumentException("A damage multiplier is at least 2: " + multiplier);
        }
        if (!DURATIONS.contains(duration)) {
            throw new IllegalArgumentException("No floating damage multiplier lasts " + duration);
        }
    }

    /**
     * "This turn, if [sources] would deal damage to a permanent or player, it deals double that damage to that
     * permanent or player instead" (Overblaze over {@link Subjects#target()}).
     */
    public static MultiplyDamageFromSourcesEffect doubling(PermanentSubject sources) {
        return new MultiplyDamageFromSourcesEffect(sources, Subjects.eachPlayer(), Subjects.allPermanents(), false, 2,
                Duration.UNTIL_END_OF_TURN);
    }

    /** As {@link #doubling}, multiplying the damage by {@code multiplier} ("triple that damage"). */
    public static MultiplyDamageFromSourcesEffect multiplying(PermanentSubject sources, int multiplier) {
        return new MultiplyDamageFromSourcesEffect(sources, Subjects.eachPlayer(), Subjects.allPermanents(), false,
                multiplier, Duration.UNTIL_END_OF_TURN);
    }

    /** This effect multiplying only combat damage. */
    public MultiplyDamageFromSourcesEffect combatDamageOnly() {
        return new MultiplyDamageFromSourcesEffect(sources, toPlayers, toPermanents, true, multiplier, duration);
    }

    /**
     * This effect multiplying only damage dealt to {@code players} (null: no player) and {@code permanents} (a
     * {@link PermanentSubject.ControlledBy}; null: no permanent).
     */
    public MultiplyDamageFromSourcesEffect onlyTo(PlayerSubject players, PermanentSubject permanents) {
        return new MultiplyDamageFromSourcesEffect(sources, players, permanents, combatOnly, multiplier, duration);
    }

    /** This effect lasting until its controller's next turn. */
    public MultiplyDamageFromSourcesEffect untilYourNextTurn() {
        return new MultiplyDamageFromSourcesEffect(sources, toPlayers, toPermanents, combatOnly, multiplier,
                Duration.UNTIL_YOUR_NEXT_TURN);
    }

    @Override
    public boolean isDoublingEffect() {
        return multiplier == 2;
    }

    @Override
    public TargetSpec targetSpec() {
        return sources.declaresTarget() ? TargetSpec.benign(TargetPredicates.permanent()) : TargetSpec.NONE;
    }
}
