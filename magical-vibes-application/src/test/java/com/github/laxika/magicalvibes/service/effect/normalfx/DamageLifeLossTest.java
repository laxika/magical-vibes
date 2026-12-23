package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DamageLifeLossTest {

    @Mock
    private GameQueryService gameQueryService;

    private final UUID playerId = UUID.randomUUID();
    private GameData gameData;

    @BeforeEach
    void setUp() {
        gameData = new GameData(UUID.randomUUID(), "test", playerId, "Alice");
    }

    private int lifeAfter(int life, int damage, int gained, int multiplier, int floor) {
        gameData.playerLifeTotals.put(playerId, life);
        when(gameQueryService.opponentLifeLossMultiplier(gameData, playerId)).thenReturn(multiplier);
        when(gameQueryService.damageLifeFloor(eq(gameData), eq(playerId), anyInt())).thenReturn(floor);
        return DamageLifeLoss.lifeAfterDamage(gameQueryService, gameData, playerId, damage, gained);
    }

    @Test
    @DisplayName("Without a floor the life total may become negative")
    void noFloor() {
        assertThat(lifeAfter(2, 5, 0, 1, 0)).isEqualTo(-3);
    }

    @Test
    @DisplayName("The floor applies to the multiplied loss")
    void floorAppliesAfterTheMultiplier() {
        assertThat(lifeAfter(5, 3, 0, 2, 1)).isEqualTo(1);
    }

    @Test
    @DisplayName("Life gained in the same event can keep the floor from applying")
    void simultaneousGainCounts() {
        assertThat(lifeAfter(3, 3, 2, 1, 1)).isZero();
    }

    @Test
    @DisplayName("When the floor applies, the life gained in the same event ends on it")
    void floorIsReachedAfterTheGain() {
        assertThat(lifeAfter(2, 5, 2, 1, 1)).isEqualTo(-1);
    }

    @Test
    @DisplayName("Damage is capped by a floor only when it would reduce the life total below it")
    void cappedByFloor() {
        lifeAfter(3, 0, 0, 1, 1);

        assertThat(DamageLifeLoss.isCappedByFloor(gameQueryService, gameData, playerId, 2)).isFalse();
        assertThat(DamageLifeLoss.isCappedByFloor(gameQueryService, gameData, playerId, 3)).isTrue();
    }

    @Test
    @DisplayName("Without a floor no damage is capped")
    void notCappedWithoutFloor() {
        lifeAfter(3, 0, 0, 1, 0);

        assertThat(DamageLifeLoss.isCappedByFloor(gameQueryService, gameData, playerId, 30)).isFalse();
    }
}
