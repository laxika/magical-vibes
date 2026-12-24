package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AdditionalUpkeepStepEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class AdditionalUpkeepStepEffectHandlerTest {

    private static final AdditionalUpkeepStepEffect AFTER_THIS_COMBAT_PHASE =
            AdditionalUpkeepStepEffect.afterThisCombatPhase(new Fixed(2));

    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private GameLogService gameLogService;

    private final UUID player1Id = UUID.randomUUID();
    private final UUID player2Id = UUID.randomUUID();
    private GameData gd;
    private AdditionalUpkeepStepEffectHandler handler;

    @BeforeEach
    void setUp() {
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.addAll(List.of(player1Id, player2Id));
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.activePlayerId = player1Id;
        gd.currentStep = TurnStep.COMBAT_DAMAGE;
        lenient().when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(2);
        handler = new AdditionalUpkeepStepEffectHandler(amountEvaluationService, gameLogService);
    }

    @Test
    @DisplayName("Upkeep steps you get after this combat phase come before the second main phase")
    void afterThisCombatPhase() {
        handler.resolve(gd, triggerControlledBy(player1Id), AFTER_THIS_COMBAT_PHASE);

        assertThat(PhaseFixtures.upcomingPhases(gd)).containsExactly(
                TurnStep.UPKEEP, TurnStep.UPKEEP, TurnStep.POSTCOMBAT_MAIN, TurnStep.END_STEP);
    }

    @Test
    @DisplayName("You get no upkeep steps in another player's turn (CR 500.10a)")
    void noStepsInAnotherPlayersTurn() {
        handler.resolve(gd, triggerControlledBy(player2Id), AFTER_THIS_COMBAT_PHASE);

        assertThat(PhaseFixtures.upcomingPhases(gd)).isEmpty();
    }

    private static StackEntry triggerControlledBy(UUID controllerId) {
        Card source = new Card();
        source.setName("Source");
        return TestStackDoor.triggered(source, controllerId, "Source", List.of(AFTER_THIS_COMBAT_PHASE));
    }
}
