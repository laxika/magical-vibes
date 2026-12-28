package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.MCTSEngine;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;

import java.util.List;
import java.util.stream.IntStream;


abstract class HardAiDecisionEngineTestSupport {

    /**
     * Iterations of a seeded search unless a test asks for its own number: about what the live AI's think time buys
     * ({@link MCTSEngine#DEFAULT_TIME_BUDGET_MS}). A decision that needs more to come out right is one the live AI
     * gets wrong, so pin what the rollouts draw ({@link #pinLibrariesAndHands}) or widen the gap instead of raising it.
     */
    protected static final int SEARCH_ITERATIONS = 100;

    protected GameTestHarness harness;
    protected Player player1;
    protected Player player2;
    protected GameData gd;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        player1 = harness.getPlayer1();
        player2 = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
    }

    protected HardAiDecisionEngine createHardAi(Player aiPlayer) {
        return createHardAi(aiPlayer, SEARCH_ITERATIONS);
    }

    protected HardAiDecisionEngine createHardAi(Player aiPlayer, int maxIterations) {
        FakeConnection aiConn = new FakeConnection("ai-hard-test");
        harness.getSessionManager().registerPlayer(aiConn, aiPlayer.getId(), aiPlayer.getUsername());
        HardAiDecisionEngine ai = new HardAiDecisionEngine(
                gd.id, aiPlayer, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(), harness.getCastingPermissionService(), harness.getTargetValidationService(), harness.getTargetLegalityService());
        ai.setMctsEngine(new MCTSEngine(HeadlessSimulationContext.getSimulator(), 42L, maxIterations));
        return ai;
    }

    protected enum Difficulty { EASY, MEDIUM, HARD }

    /** An AI of {@code difficulty} for player1 that acts through {@code gameService}. */
    protected AiDecisionEngine createAi(Difficulty difficulty, GameService gameService) {
        FakeConnection connection = new FakeConnection("ai-refusal-test");
        harness.getSessionManager().registerPlayer(connection, player1.getId(), player1.getUsername());
        return switch (difficulty) {
            case EASY -> new EasyAiDecisionEngine(gd.id, player1, harness.getGameRegistry(), gameService,
                    harness.getGameQueryService(), harness.getBlockLegalityService(),
                    harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                    harness.getCastingCostService(), harness.getCastingPermissionService(),
                    harness.getTargetValidationService(), harness.getTargetLegalityService());
            case MEDIUM -> new MediumAiDecisionEngine(gd.id, player1, harness.getGameRegistry(), gameService,
                    harness.getGameQueryService(), harness.getBlockLegalityService(),
                    harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                    harness.getCastingCostService(), harness.getCastingPermissionService(),
                    harness.getTargetValidationService(), harness.getTargetLegalityService());
            case HARD -> {
                HardAiDecisionEngine hard = new HardAiDecisionEngine(gd.id, player1, harness.getGameRegistry(),
                        gameService, harness.getGameQueryService(), harness.getBlockLegalityService(),
                        harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                        harness.getCastingCostService(), harness.getCastingPermissionService(),
                        harness.getTargetValidationService(), harness.getTargetLegalityService());
                hard.setMctsEngine(new MCTSEngine(
                        HeadlessSimulationContext.getSimulator(), 42L,
                        SEARCH_ITERATIONS));
                yield hard;
            }
        };
    }

    protected AiDecisionEngine createAi(Difficulty difficulty) {
        return createAi(difficulty, harness.getGameService());
    }

    protected void givePlayerIslands(Player player, int count) {
        for (int i = 0; i < count; i++) {
            Permanent island = new Permanent(new Island());
            island.setSummoningSick(false);
            gd.playerBattlefields.get(player.getId()).add(island);
        }
    }

    protected void giveAiPriority(Player aiPlayer) {
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
    }

    /**
     * Replaces both players' hands and libraries with cards that cannot change the board, so the
     * rollouts measure the decision under test and nothing else. A seeded {@link MCTSEngine} is not
     * on its own enough for a reproducible verdict: {@code GameSetupService} shuffles both libraries
     * with an unseeded {@code Random} and deals random opening hands, and the rollouts draw from
     * them and cast what they draw. Use this wherever the margin between the two root actions is
     * thinner than the swing one drawn creature is worth.
     */
    protected void pinLibrariesAndHands() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, inertLibrary());
        harness.setLibrary(player2, inertLibrary());
    }

    protected static List<Card> inertLibrary() {
        return IntStream.range(0, 30).mapToObj(i -> (Card) new Forest()).toList();
    }

}
