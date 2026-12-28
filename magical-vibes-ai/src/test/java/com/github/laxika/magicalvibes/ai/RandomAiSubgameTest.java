package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Shahrazad;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** Two scheduled Random AIs, wired as in {@link RandomAiFuzzTest}, play a subgame through to its end. */
@Tag("scryfall")
class RandomAiSubgameTest {

    @Test
    @Timeout(120)
    @DisplayName("AIs registered under the main game play its subgame to the end without losing a card")
    void aisPlaySubgameToTheEnd() throws Exception {
        GameTestHarness harness = new GameTestHarness();
        GameData gd = harness.getGameData();
        Player player1 = harness.getPlayer1();
        Player player2 = harness.getPlayer2();
        harness.skipMulligan();

        Card shahrazad = new Shahrazad();
        Map<UUID, String> cardNames = new HashMap<>(Map.of(shahrazad.getId(), shahrazad.getName()));
        for (Player player : List.of(player1, player2)) {
            List<Card> library = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                Card plains = new Plains();
                library.add(plains);
                cardNames.put(plains.getId(), plains.getName());
            }
            harness.setLibrary(player, library);
            harness.setHand(player, List.of());
        }
        FuzzInvariants invariants = new FuzzInvariants(harness.getGameQueryService(), cardNames);

        harness.getSessionManager().unregisterSession(harness.getConn1().getId());
        harness.getSessionManager().unregisterSession(harness.getConn2().getId());
        FuzzTelemetry telemetry = new FuzzTelemetry();
        AiDecisionScheduler scheduler1 = new AiDecisionScheduler("ai-subgame-1", engine(harness, player1, telemetry), 0);
        AiDecisionScheduler scheduler2 = new AiDecisionScheduler("ai-subgame-2", engine(harness, player2, telemetry), 0);
        gd.aiPlayerIds.addAll(List.of(player1.getId(), player2.getId()));
        AiDecisionEventSubscriber aiEvents = new AiDecisionEventSubscriber(harness.getGameRegistry());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, shahrazad, "{W}{W}");
        aiEvents.register(gd.id, player1.getId(), scheduler1);
        aiEvents.register(gd.id, player2.getId(), scheduler2);
        AutoCloseable subscription = harness.subscribeToGameEvents(aiEvents);
        try {
            harness.getGameService().passPriority(gd, player1);
            while (!subgameEnded(gd)) {
                assertThat(invariants.check(gd)).isNull();
                Thread.sleep(20);
            }
            assertThat(invariants.check(gd)).isNull();
        } finally {
            subscription.close();
            scheduler1.close();
            scheduler2.close();
            scheduler1.awaitTermination(5, TimeUnit.SECONDS);
            scheduler2.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    /** The AIs' threads go on logging meanwhile, so the log is held while it is read. */
    private static boolean subgameEnded(GameData gd) {
        synchronized (gd.gameLog) {
            return gd.gameLog.stream().anyMatch(entry -> entry.plainText().contains("won the subgame")
                    || entry.plainText().contains("The subgame ended in a draw"));
        }
    }

    private RandomAiDecisionEngine engine(GameTestHarness harness, Player player, FuzzTelemetry telemetry) {
        return new RandomAiDecisionEngine(harness.getGameData().id, player, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                harness.getCastingCostService(), harness.getCastingPermissionService(),
                harness.getTargetValidationService(), harness.getTargetLegalityService(), new Random(1), telemetry);
    }
}
