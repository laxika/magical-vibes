package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameRandom;
import com.github.laxika.magicalvibes.model.effect.RollWithAdvantageEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DiceRollServiceTest {

    private final UUID playerId = UUID.randomUUID();
    private final GameData gameData = mock(GameData.class);
    private final GameQueryService gameQueryService = mock(GameQueryService.class);

    @Test
    @DisplayName("Without extra-die effects, every die rolled is kept in order")
    void keepsEveryDieWithoutAdvantage() {
        SequencedDiceRollService service = serviceRolling(4, 1, 3);

        assertThat(service.rollDice(gameData, playerId, 4, 2)).containsExactly(4, 1);
        assertThat(service.rollCount).isEqualTo(2);
    }

    @Test
    @DisplayName("One extra-die effect adds a die and ignores the lower result of a single-die roll")
    void ignoresTheLowerOfTwoDice() {
        extraDice(1);
        SequencedDiceRollService service = serviceRolling(1, 3);

        assertThat(service.rollDice(gameData, playerId, 4, 1)).containsExactly(3);
        assertThat(service.rollCount).isEqualTo(2);
    }

    @Test
    @DisplayName("Extra dice are added to the whole roll, and as many lowest results are ignored")
    void ignoresAsManyLowestResultsAsExtraDice() {
        extraDice(2);
        SequencedDiceRollService service = serviceRolling(5, 2, 6, 1);

        assertThat(service.rollDice(gameData, playerId, 6, 2)).containsExactly(5, 6);
        assertThat(service.rollCount).isEqualTo(4);
    }

    @Test
    @DisplayName("When several dice tie for the lowest result, only one is ignored per extra die")
    void ignoresOnlyOneOfTiedLowestResults() {
        extraDice(1);
        SequencedDiceRollService service = serviceRolling(2, 2, 2);

        assertThat(service.rollDice(gameData, playerId, 4, 2)).containsExactly(2, 2);
    }

    @Test
    @DisplayName("A die shows only results from one to its number of sides")
    void rollsWithinTheNumberOfSides() {
        gameData.random = new GameRandom(1);
        DiceRollService service = new DiceRollService();

        for (int i = 0; i < 200; i++) {
            assertThat(service.roll(gameData, 4)).isBetween(1, 4);
        }
        assertThat(service.roll(gameData, 1)).isEqualTo(1);
    }

    @Test
    @DisplayName("A die with no sides can't be rolled")
    void rejectsDieWithoutSides() {
        gameData.random = new GameRandom(1);
        assertThatThrownBy(() -> new DiceRollService().roll(gameData, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    private void extraDice(int count) {
        when(gameQueryService.countPlayerControlledStaticEffects(gameData, playerId, RollWithAdvantageEffect.class))
                .thenReturn(count);
    }

    private SequencedDiceRollService serviceRolling(int... results) {
        SequencedDiceRollService service = new SequencedDiceRollService(results);
        ReflectionTestUtils.setField(service, "gameQueryService", gameQueryService);
        return service;
    }

    private static final class SequencedDiceRollService extends DiceRollService {

        private final int[] results;
        private int rollCount;

        private SequencedDiceRollService(int... results) {
            this.results = results;
        }

        @Override
        public int roll(GameData gameData, int sides) {
            return results[rollCount++];
        }
    }
}
