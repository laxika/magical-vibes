package com.github.laxika.magicalvibes.model.amount;

/**
 * The number of times the source permanent has attacked this turn, or this game when {@code wholeGame} is set; 0
 * without a source permanent. Read through {@code DynamicStaticBoostEffect.amountsFromTarget} it counts each affected
 * creature's attacks: "each creature you
 * control gets +1/+0 for each time it has attacked this turn" (Moraug, Fury of Akoum); read from the source, "this
 * creature gets +2/+2 for each time it attacked this game" (Rampaging Ursaguana, {@code Scaled} by 2).
 */
public record TimesSourceAttacked(boolean wholeGame) implements DynamicAmount {

    /** Times the source permanent has attacked this turn. */
    public static TimesSourceAttacked thisTurn() {
        return new TimesSourceAttacked(false);
    }

    /** Times the source permanent has attacked this game. */
    public static TimesSourceAttacked thisGame() {
        return new TimesSourceAttacked(true);
    }
}
