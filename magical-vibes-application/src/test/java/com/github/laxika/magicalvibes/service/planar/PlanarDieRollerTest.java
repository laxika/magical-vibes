package com.github.laxika.magicalvibes.service.planar;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameRandom;
import com.github.laxika.magicalvibes.model.planar.PlanarDieResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The planar die")
class PlanarDieRollerTest {

    private final GameData game = new GameData(UUID.randomUUID(), "game", UUID.randomUUID(), "player");

    @Test
    @DisplayName("Four of its six sides are blank, one is chaos and one is the planeswalker symbol")
    void sidesHaveTheRightOdds() {
        game.random = new GameRandom(1);
        Map<PlanarDieResult, Integer> counts = new EnumMap<>(PlanarDieResult.class);
        for (int i = 0; i < 6_000; i++) {
            counts.merge(new PlanarDieRoller().roll(game), 1, Integer::sum);
        }

        assertThat(counts.get(PlanarDieResult.BLANK)).isBetween(3_800, 4_200);
        assertThat(counts.get(PlanarDieResult.CHAOS)).isBetween(850, 1_150);
        assertThat(counts.get(PlanarDieResult.PLANESWALKER)).isBetween(850, 1_150);
    }

    @ParameterizedTest
    @EnumSource(PlanarDieResult.class)
    @DisplayName("The side named for a result shows that result")
    void sideShowsItsResult(PlanarDieResult result) {
        game.random = new GameRandom(1) {
            @Override
            public int rollDie(int sides) {
                return PlanarDieRoller.sideShowing(result);
            }
        };

        assertThat(new PlanarDieRoller().roll(game)).isEqualTo(result);
    }
}
