package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The cost-modifier state of the cast in progress")
class GameDataCastCostScopeTest {

    private GameData gameData;

    @BeforeEach
    void setUp() {
        gameData = new GameData(UUID.randomUUID(), "cast scope", UUID.randomUUID(), "Owner");
    }

    @Test
    @DisplayName("With no cast in progress every value reads as empty")
    void emptyWithoutCast() {
        assertThat(gameData.castInProgress).isNull();
        assertThat(gameData.beholdCostWaivedCardId()).isNull();
        assertThat(gameData.flashSurchargeCardId()).isNull();
        assertThat(gameData.castCostMinimumManaOffset()).isZero();
        assertThat(gameData.currentCastSacrificedPermanentIds()).isEmpty();
    }

    @Test
    @DisplayName("A cast in progress reads its own scope's values")
    void readsOpenScope() {
        CastCostScope scope = openScope();

        assertThat(gameData.beholdCostWaivedCardId()).isEqualTo(scope.beholdCostWaivedCardId);
        assertThat(gameData.flashSurchargeCardId()).isEqualTo(scope.flashSurchargeCardId);
        assertThat(gameData.castCostMinimumManaOffset()).isEqualTo(3);
        assertThat(gameData.currentCastSacrificedPermanentIds()).isEqualTo(scope.sacrificedPermanentIds);
    }

    @Test
    @DisplayName("A simulation copy carries an independent copy of the scope")
    void simulationCopyCopiesScope() {
        CastCostScope scope = openScope();

        GameData copy = gameData.simulationCopy();
        copy.castInProgress.sacrificedPermanentIds.add(UUID.randomUUID());
        copy.castInProgress.minimumManaOffset = 5;

        assertThat(copy.castInProgress).isNotSameAs(scope);
        assertThat(copy.beholdCostWaivedCardId()).isEqualTo(scope.beholdCostWaivedCardId);
        assertThat(copy.flashSurchargeCardId()).isEqualTo(scope.flashSurchargeCardId);
        assertThat(gameData.castCostMinimumManaOffset()).isEqualTo(3);
        assertThat(gameData.currentCastSacrificedPermanentIds()).hasSize(1);
    }

    @Test
    @DisplayName("A simulation copy taken between casts has no scope")
    void simulationCopyWithoutCast() {
        assertThat(gameData.simulationCopy().castInProgress).isNull();
    }

    private CastCostScope openScope() {
        CastCostScope scope = new CastCostScope();
        scope.beholdCostWaivedCardId = UUID.randomUUID();
        scope.flashSurchargeCardId = UUID.randomUUID();
        scope.minimumManaOffset = 3;
        scope.sacrificedPermanentIds.add(UUID.randomUUID());
        gameData.castInProgress = scope;
        return scope;
    }
}
