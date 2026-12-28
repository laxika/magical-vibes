package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameRandom;
import com.github.laxika.magicalvibes.model.effect.RollWithAdvantageEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class DiceRollServiceTest {

    private final UUID playerId = UUID.randomUUID();
    private final GameData gameData = mock(GameData.class);
    private final GameQueryService gameQueryService = mock(GameQueryService.class);
    private final GameRandom random = mock(GameRandom.class);
    private final DiceRollService service = new DiceRollService(gameQueryService);

    @BeforeEach
    void setUp() {
        gameData.random = random;
    }

    @Test
    @DisplayName("Without extra-die effects, every die rolled is kept in order")
    void keepsEveryDieWithoutAdvantage() {
        nextRolls(4, 4, 1, 3);

        assertThat(service.rollDice(gameData, playerId, 4, 2)).containsExactly(4, 1);
        assertRolled(4, 2);
    }

    @Test
    @DisplayName("One extra-die effect adds a die and ignores the lower result of a single-die roll")
    void ignoresTheLowerOfTwoDice() {
        extraDice(1);
        nextRolls(4, 1, 3);

        assertThat(service.rollDice(gameData, playerId, 4, 1)).containsExactly(3);
        assertRolled(4, 2);
    }

    @Test
    @DisplayName("Extra dice are added to the whole roll, and as many lowest results are ignored")
    void ignoresAsManyLowestResultsAsExtraDice() {
        extraDice(2);
        nextRolls(6, 5, 2, 6, 1);

        assertThat(service.rollDice(gameData, playerId, 6, 2)).containsExactly(5, 6);
        assertRolled(6, 4);
    }

    @Test
    @DisplayName("When several dice tie for the lowest result, only one is ignored per extra die")
    void ignoresOnlyOneOfTiedLowestResults() {
        extraDice(1);
        nextRolls(4, 2, 2, 2);

        assertThat(service.rollDice(gameData, playerId, 4, 2)).containsExactly(2, 2);
    }

    private void extraDice(int count) {
        when(gameQueryService.countPlayerControlledStaticEffects(gameData, playerId, RollWithAdvantageEffect.class))
                .thenReturn(count);
    }

    private void nextRolls(int sides, Integer first, Integer... others) {
        when(random.rollDie(sides)).thenReturn(first, others);
    }

    private void assertRolled(int sides, int count) {
        verify(random, times(count)).rollDie(sides);
        verifyNoMoreInteractions(random);
    }
}
