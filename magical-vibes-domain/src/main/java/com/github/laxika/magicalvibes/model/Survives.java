package com.github.laxika.magicalvibes.model;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a field of {@link GameData} that keeps its value as the turn or the game restarts. Every other field gets the
 * value it had as the turn began ({@link GameData#restoreTurnStartSnapshot}), or the one it has in a new game
 * ({@link GameData#restartGame}), so a new field takes part in both unless it says otherwise here.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Survives {

    /** What the field survives. */
    Restart[] value();

    /** Why it does. */
    String why();

    enum Restart {
        /** The turn starts over ({@code RestartTurnEffect}). */
        TURN,
        /** The game ends and the same players start a new one with the same cards (CR 728.1, 728.2). */
        GAME
    }
}
