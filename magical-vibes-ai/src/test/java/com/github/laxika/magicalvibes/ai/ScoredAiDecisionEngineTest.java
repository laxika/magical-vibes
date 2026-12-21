package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
class ScoredAiDecisionEngineTest {

    private GameTestHarness harness;
    private Player human;
    private Player aiPlayer;
    private GameData gd;
    private FixedScoreAi ai;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        human = harness.getPlayer1();
        aiPlayer = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        harness.clearMessages();
        harness.getSessionManager().registerPlayer(new FakeConnection("ai-scored-test"), aiPlayer.getId(), "Bob");
        ai = new FixedScoreAi(harness, aiPlayer);
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefieldAndReturn(aiPlayer, new Forest());
        }
    }

    private void giveAiPriority(Player activePlayer, TurnStep step) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(step);
        harness.clearPriorityPassed();
        gd.status = GameStatus.RUNNING;
        gd.interaction.clearAwaitingInput();
        gd.stack.clear();
        if (activePlayer == human) {
            gd.priorityPassedBy.add(human.getId());
        }
    }

    @Test
    @DisplayName("Casts the highest-scored spell in its main phase")
    void castsHighestScoredSpell() {
        Card elves = new LlanowarElves();
        Card bears = new GrizzlyBears();
        harness.setHand(aiPlayer, List.of(elves, bears));
        ai.scores.put(elves.getName(), 1.0);
        ai.scores.put(bears.getName(), 5.0);
        giveAiPriority(aiPlayer, TurnStep.PRECOMBAT_MAIN);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(bears);
    }

    @Test
    @DisplayName("Among equally scored spells casts the one earliest in hand")
    void tieGoesToEarliestCardInHand() {
        Card elves = new LlanowarElves();
        Card bears = new GrizzlyBears();
        harness.setHand(aiPlayer, List.of(elves, bears));
        ai.scores.put(elves.getName(), 3.0);
        ai.scores.put(bears.getName(), 3.0);
        giveAiPriority(aiPlayer, TurnStep.PRECOMBAT_MAIN);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(elves);
    }

    @Test
    @DisplayName("Casts nothing when no spell scores above zero")
    void castsNothingWithoutPositiveScore() {
        Card bears = new GrizzlyBears();
        harness.setHand(aiPlayer, List.of(bears));
        ai.scores.put(bears.getName(), 0.0);
        giveAiPriority(aiPlayer, TurnStep.PRECOMBAT_MAIN);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(bears);
    }

    @Test
    @DisplayName("Holds an instant while its window is closed")
    void holdsInstantWhileWindowClosed() {
        Permanent bears = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        bears.setSummoningSick(false);
        Card giantGrowth = new GiantGrowth();
        harness.setHand(aiPlayer, List.of(giantGrowth));
        ai.scores.put(giantGrowth.getName(), 4.0);
        ai.windowOpen = false;
        giveAiPriority(human, TurnStep.DECLARE_ATTACKERS);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(aiPlayer.getId())).containsExactly(giantGrowth);
    }

    @Test
    @DisplayName("Casts an instant on the opponent's turn when its window is open")
    void castsInstantWhenWindowOpen() {
        Permanent bears = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());
        bears.setSummoningSick(false);
        Card giantGrowth = new GiantGrowth();
        harness.setHand(aiPlayer, List.of(giantGrowth));
        ai.scores.put(giantGrowth.getName(), 4.0);
        ai.windowOpen = true;
        giveAiPriority(human, TurnStep.DECLARE_ATTACKERS);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(giantGrowth);
    }

    /** A scored AI whose scores are set per card name and whose instant window is one switch. */
    private static final class FixedScoreAi extends ScoredAiDecisionEngine {

        private final Map<String, Double> scores = new HashMap<>();
        private boolean windowOpen;

        FixedScoreAi(GameTestHarness harness, Player aiPlayer) {
            super(harness.getGameData().id, aiPlayer, harness.getGameRegistry(),
                    new AiGameActions(harness.getGameData().id, aiPlayer, harness.getGameService(),
                            harness.getGameRegistry()),
                    harness.getGameQueryService(), harness.getBlockLegalityService(),
                    harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                    harness.getCastingCostService(), harness.getCastingPermissionService(),
                    harness.getTargetValidationService(), harness.getTargetLegalityService());
        }

        @Override
        protected double scoreHandCast(GameData gameData, Card card) {
            return scores.getOrDefault(card.getName(), 0.0);
        }

        @Override
        protected boolean instantWindowOpen(GameData gameData, Card card) {
            return windowOpen;
        }

        @Override
        protected String logLabel() {
            return "AI (Test)";
        }

        @Override
        protected void handleAttackers(GameData gameData) {
        }

        @Override
        protected void handleBlockers(GameData gameData) {
        }
    }
}
