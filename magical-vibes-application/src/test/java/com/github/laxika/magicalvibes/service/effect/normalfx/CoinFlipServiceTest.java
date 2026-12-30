package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.RecordedCoinFlip;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

@DisplayName("CoinFlipService")
class CoinFlipServiceTest {

    private final UUID playerId = UUID.randomUUID();
    private final GameData gameData = new GameData(UUID.randomUUID(), "coins", playerId, "Player");
    private final CoinFlipService service = new CoinFlipService(mock(GameQueryService.class));

    @Nested
    @DisplayName("Whether a kept result can still be chosen")
    class CanChooseResult {

        @Test
        @DisplayName("A recorded coin whose result waits for a choice can be chosen")
        void awaitingCoinCanBeChosen() {
            gameData.coinFlipReplay.record(List.of(new RecordedCoinFlip(playerId, null, 2, 1, false, null)));

            assertThat(service.canChooseResult(gameData, 0)).isTrue();
        }

        @Test
        @DisplayName("A coin whose result was already chosen can't be chosen again")
        void chosenCoinCannotBeChosenAgain() {
            gameData.coinFlipReplay.record(List.of(new RecordedCoinFlip(playerId, null, 2, 1, false, null)));
            service.chooseResult(gameData, 0, true);

            assertThat(service.canChooseResult(gameData, 0)).isFalse();
        }

        @Test
        @DisplayName("An index no coin was recorded at can't be chosen")
        void unrecordedIndexCannotBeChosen() {
            assertThat(service.canChooseResult(gameData, 0)).isFalse();
            assertThat(service.canChooseResult(gameData, -1)).isFalse();
        }
    }
}
