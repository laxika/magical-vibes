package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "[Players'] speed increases by N", "reduce [player]'s speed by N" (CR 702.179): each player {@code players} names, as
 * the effect resolves, has their speed changed by {@code amount}. A player with no speed who is told to increase it
 * gets that much speed (CR 702.179c); a player with no speed has none to reduce. A reduction stops at {@code minimum}
 * ("this effect can't reduce their speed below 1", Spikeshell Harrier) and never takes a speed below 0. Speed's
 * inherent ability (CR 702.179d) is {@code increase(you(), 1)} behind its "if your speed is less than 4".
 *
 * <p>Declares no target: its players are named without one (a target player would be a part to add).
 *
 * @param players whose speed changes
 * @param amount  how much: positive increases, negative reduces; never 0
 * @param minimum the speed a reduction can't take a player below; 0 when the effect states none
 */
public record ChangeSpeedEffect(PlayerSubject players, int amount, int minimum) implements CardEffect {

    public ChangeSpeedEffect {
        Objects.requireNonNull(players, "players");
        if (players.declaresTarget()) {
            throw new IllegalArgumentException("A speed change names its players without a target: " + players);
        }
        if (amount == 0) {
            throw new IllegalArgumentException("A speed change changes it");
        }
        if (minimum < 0 || amount > 0 && minimum != 0) {
            throw new IllegalArgumentException("Only a reduction states a minimum, and it isn't negative: " + minimum);
        }
    }

    /** "[Players'] speed increases by {@code amount}". */
    public static ChangeSpeedEffect increase(PlayerSubject players, int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("An increase is positive: " + amount);
        }
        return new ChangeSpeedEffect(players, amount, 0);
    }

    /** "Reduce [players'] speed by {@code amount}. This effect can't reduce their speed below {@code minimum}." */
    public static ChangeSpeedEffect reduce(PlayerSubject players, int amount, int minimum) {
        if (amount <= 0) {
            throw new IllegalArgumentException("A reduction is by a positive amount: " + amount);
        }
        return new ChangeSpeedEffect(players, -amount, minimum);
    }
}
