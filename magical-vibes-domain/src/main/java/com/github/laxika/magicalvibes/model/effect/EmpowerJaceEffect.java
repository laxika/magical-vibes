package com.github.laxika.magicalvibes.model.effect;

/**
 * "Empower Jace N": as it resolves, the controller creates a blue Jace planeswalker token with 0 loyalty,
 * "[−1]: Surveil 1" and "[−3]: Draw a card." when they control no Jace planeswalker token, chooses one Jace
 * planeswalker token they control (asked only when several could be chosen) and puts N loyalty counters on it. A
 * nontoken Jace is never chosen. The chosen token is {@code Subjects.thisWay(StepKind.CHOOSE)} after it.
 *
 * @param count N, the loyalty counters put on the chosen token
 */
public record EmpowerJaceEffect(int count) implements CardEffect {

    public EmpowerJaceEffect {
        if (count < 0) {
            throw new IllegalArgumentException("Empower count must not be negative");
        }
    }
}
