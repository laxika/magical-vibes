package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DoublingEffect;
import com.github.laxika.magicalvibes.model.effect.MaroGoneNutsEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

/** Shared rules support for the playtest card Maro's Gone Nuts. */
public final class MaroGoneNutsSupport {

    private MaroGoneNutsSupport() {
    }

    /** Returns the factor by which each doubling effect is upgraded on the current battlefield. */
    public static int doublingFactor(GameQueryService gameQueryService, GameData gameData) {
        return powerOfTwo(gameQueryService.staticAbilitiesInForce().all(gameData, MaroGoneNutsEffect.class).size());
    }

    /** Returns whether an effect is one of the effects Maro's Gone Nuts modifies. */
    public static boolean isDoublingEffect(CardEffect effect) {
        return effect instanceof DoublingEffect doubling && doubling.isDoublingEffect();
    }

    /** Applies Maro's multiplier to the result of one doubling effect. */
    public static int apply(GameQueryService gameQueryService, GameData gameData, CardEffect effect, int value) {
        return isDoublingEffect(effect) ? value * doublingFactor(gameQueryService, gameData) : value;
    }

    /**
     * Returns the amount a doubling effect adds to {@code current} when it is applied as an
     * increase: a plain doubling adds {@code current}, and under Maro's multiplier the doubling
     * multiplies by {@code 2 * doublingFactor}, so it adds {@code current * (2 * doublingFactor - 1)}.
     */
    public static int doublingIncrease(GameQueryService gameQueryService, GameData gameData, CardEffect effect,
                                       int current) {
        return isDoublingEffect(effect) ? current * (apply(gameQueryService, gameData, effect, 2) - 1) : current;
    }

    private static int powerOfTwo(int exponent) {
        int result = 1;
        for (int i = 0; i < exponent; i++) {
            result *= 2;
        }
        return result;
    }
}
