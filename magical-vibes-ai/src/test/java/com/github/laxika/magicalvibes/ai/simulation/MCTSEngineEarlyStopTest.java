package com.github.laxika.magicalvibes.ai.simulation;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * When {@link MCTSEngine} ends a search before its budget. The simulator is a stub whose game ends after one action,
 * with a reward that depends on that action only, so how clear the decision is doesn't hang on real rollouts. Every
 * search here stays below the 100 root visits from which a lead in visits could end it too.
 */
@Tag("scryfall")
class MCTSEngineEarlyStopTest {

    private static final SimulationAction PASS = new SimulationAction.PassPriority();
    private static final SimulationAction ATTACK = new SimulationAction.DeclareAttackers(List.of(0));
    /** Each reward is its action's mean plus or minus this. */
    private static final double SPREAD = 0.05;

    private GameData gd;
    private UUID playerId;
    private double attackReward;
    private SimulationAction applied;
    private int evaluations;
    private MCTSEngine engine;

    @BeforeEach
    void setUp() {
        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        gd = harness.getGameData();
        playerId = harness.getPlayer1().getId();

        GameSimulator simulator = mock(GameSimulator.class);
        when(simulator.copyOf(any())).thenAnswer(call -> call.<GameData>getArgument(0).simulationCopy());
        doAnswer(call -> applied = call.getArgument(2)).when(simulator).applyAction(any(), any(), any());
        when(simulator.isTerminal(any())).thenReturn(true);
        when(simulator.evaluate(any(), any())).thenAnswer(call ->
                (applied == ATTACK ? attackReward : 0.5) + (evaluations++ / 2 % 2 == 0 ? SPREAD : -SPREAD));
        engine = new MCTSEngine(simulator, 42L, 500);
    }

    @Test
    @DisplayName("A search ends once one action's reward is clearly the best, however large its budget")
    void clearRewardEndsTheSearch() {
        attackReward = 0.6;

        assertThat(search(500)).isEqualTo(ATTACK);

        assertThat(engine.isLastSearchEarlyStopped()).isTrue();
        assertThat(engine.getLastSearchIterations()).isBetween(60, 90);
    }

    @Test
    @DisplayName("A search between actions of about the same reward uses its whole budget")
    void closeRewardsUseTheWholeBudget() {
        attackReward = 0.505;

        search(95);

        assertThat(engine.isLastSearchEarlyStopped()).isFalse();
        assertThat(engine.getLastSearchIterations()).isEqualTo(95);
    }

    @Test
    @DisplayName("Rewards carried over from an earlier search do not end the next one")
    void carriedOverRewardsDoNotEndTheNextSearch() {
        attackReward = 0.6;
        search(500);
        assertThat(engine.getLastSearchIterations()).isLessThan(90);

        search(10);

        assertThat(engine.getCacheHits()).isEqualTo(1);
        assertThat(engine.isLastSearchEarlyStopped()).isFalse();
        assertThat(engine.getLastSearchIterations()).isEqualTo(10);
    }

    private SimulationAction search(int budget) {
        return engine.search(gd, playerId, budget, List.of(PASS, ATTACK));
    }
}
