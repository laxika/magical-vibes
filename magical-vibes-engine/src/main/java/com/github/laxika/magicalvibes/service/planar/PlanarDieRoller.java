package com.github.laxika.magicalvibes.service.planar;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.planar.PlanarDieResult;
import org.springframework.stereotype.Component;


@Component
public class PlanarDieRoller {

    private static final int CHAOS_SIDE = 5;
    private static final int PLANESWALKER_SIDE = 6;

    public PlanarDieResult roll(GameData gameData) {
        return switch (gameData.random.rollDie(6)) {
            case CHAOS_SIDE -> PlanarDieResult.CHAOS;
            case PLANESWALKER_SIDE -> PlanarDieResult.PLANESWALKER;
            default -> PlanarDieResult.BLANK;
        };
    }

    /** A side of the die that shows {@code result}. */
    public static int sideShowing(PlanarDieResult result) {
        return switch (result) {
            case CHAOS -> CHAOS_SIDE;
            case PLANESWALKER -> PLANESWALKER_SIDE;
            case BLANK -> 1;
        };
    }
}
