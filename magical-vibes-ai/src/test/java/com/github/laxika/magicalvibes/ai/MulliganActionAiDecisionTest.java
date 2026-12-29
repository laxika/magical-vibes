package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SerumPowder;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** A scheduled AI whose mulligan decision comes while its opponent's mulligan action is pending. */
@Tag("scryfall")
class MulliganActionAiDecisionTest {

    @Test
    @Timeout(60)
    @DisplayName("An AI refused while the opponent's Serum Powder is pending decides once it is answered")
    void refusedAiDecidesOnceMulliganActionIsAnswered() throws Exception {
        GameTestHarness harness = new GameTestHarness();
        GameData gd = harness.getGameData();
        Player opponent = harness.getPlayer1();
        Player aiPlayer = harness.getPlayer2();
        harness.setHand(opponent, List.of(new SerumPowder()));
        harness.setLibrary(opponent, List.of(new Plains(), new Plains()));
        harness.setHand(aiPlayer, List.of(new Plains(), new Plains(), new Plains(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        EasyAiDecisionEngine engine = new EasyAiDecisionEngine(gd.id, aiPlayer, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                harness.getCastingCostService(), harness.getCastingPermissionService(),
                harness.getTargetValidationService(), harness.getTargetLegalityService());
        AiDecisionScheduler scheduler = new AiDecisionScheduler("ai-mulligan-action", engine, 0);
        AiDecisionEventSubscriber aiEvents = new AiDecisionEventSubscriber(harness.getGameRegistry());
        aiEvents.register(gd.id, aiPlayer.getId(), scheduler);

        try (AutoCloseable ignored = harness.subscribeToGameEvents(aiEvents)) {
            harness.getGameService().mulligan(gd, opponent);
            harness.replayPendingMulliganDecisions();
            awaitIdle(scheduler);
            assertThat(gd.playerKeptHand).doesNotContain(aiPlayer.getId());

            harness.handleMayAbilityChosen(opponent, true);
            awaitIdle(scheduler);

            assertThat(gd.playerKeptHand).contains(aiPlayer.getId());
        } finally {
            scheduler.close();
            scheduler.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private static void awaitIdle(AiDecisionScheduler scheduler) throws InterruptedException {
        while (scheduler.hasPendingWork()) {
            Thread.sleep(5);
        }
    }
}
