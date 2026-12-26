package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.s.SycoraxCommander;
import com.github.laxika.magicalvibes.cards.t.TheValeyard;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/** An AI facing the same villainous choice more than once, and one making its opponent face it in its search. */
@DisplayName("AI and villainous choices")
class VillainousChoiceAiTest extends HardAiDecisionEngineTestSupport {

    @Test
    @DisplayName("The hard AI answers a choice it faces twice once each time, and the game goes on")
    void hardAiAnswersBothTimes() {
        assertAnswersBothTimes(createHardAi(player2));
    }

    @Test
    @DisplayName("The easy AI answers a choice it faces twice once each time, and the game goes on")
    void easyAiAnswersBothTimes() {
        harness.getSessionManager().registerPlayer(new FakeConnection("ai-easy-test"), player2.getId(),
                player2.getUsername());
        assertAnswersBothTimes(new EasyAiDecisionEngine(gd.id, player2, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                harness.getCastingCostService(), harness.getCastingPermissionService(),
                harness.getTargetValidationService(), harness.getTargetLegalityService()));
    }

    @Test
    @DisplayName("The hard AI's search plays through a choice its opponent faces twice and casts the creature that asks it")
    void hardAiSearchesThroughTheRepeatedChoice() {
        HardAiDecisionEngine ai = createHardAi(player1, 50);
        harness.addToBattlefield(player1, new TheValeyard());
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefield(player1, new Swamp());
            harness.addToBattlefield(player1, new Mountain());
        }
        harness.setHand(player2, List.of(new Forest(), new Forest(), new Forest()));
        giveAiPriority(player1);
        harness.setHand(player1, List.of(new SycoraxCommander()));

        assertTimeoutPreemptively(Duration.ofSeconds(60), () -> ai.handleEvent(AiDecisionKind.GAME_STATE));

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    private void assertAnswersBothTimes(AiDecisionEngine ai) {
        harness.addToBattlefield(player1, new TheValeyard());
        harness.setHand(player1, List.of(new SycoraxCommander()));
        harness.setHand(player2, List.of(new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        gd.status = GameStatus.RUNNING;

        ai.handleEvent(AiDecisionKind.INTERACTION);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player2.getId());
        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }
}
