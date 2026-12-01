package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.ThornElemental;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A blocked attacker without trample that may assign its combat damage as though it weren't blocked (Thorn
 * Elemental) deals all of it either to the defending player or among its blockers, never split between them. The
 * AI used to answer with a trample-style split the engine rejects, re-sending it forever.
 */
@Tag("scryfall")
class AsThoughUnblockedDamageAiTest {

    private GameTestHarness harness;
    private GameData gd;
    private Player aiPlayer;
    private Player defendingPlayer;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        gd = harness.getGameData();
        aiPlayer = harness.getPlayer1();
        defendingPlayer = harness.getPlayer2();
        harness.skipMulligan();
    }

    @ParameterizedTest(name = "{0} AI")
    @ValueSource(strings = {"easy", "medium", "hard"})
    @DisplayName("Kills the blocker with all damage instead of splitting it with the defending player")
    void killsBlockerWithoutSplitting(String difficulty) {
        harness.setLife(defendingPlayer, 20);
        Permanent blocker = blockThornElemental();

        answerDamageAssignment(difficulty);

        assertThat(gd.playerBattlefields.get(defendingPlayer.getId())).doesNotContain(blocker);
        assertThat(gd.playerLifeTotals.get(defendingPlayer.getId())).isEqualTo(20);
    }

    @ParameterizedTest(name = "{0} AI")
    @ValueSource(strings = {"easy", "medium", "hard"})
    @DisplayName("Assigns all damage to the defending player when that is lethal")
    void assignsAllDamageToPlayerWhenLethal(String difficulty) {
        harness.setLife(defendingPlayer, 5);
        Permanent blocker = blockThornElemental();

        answerDamageAssignment(difficulty);

        assertThat(gd.playerLifeTotals.get(defendingPlayer.getId())).isEqualTo(-2);
        assertThat(blocker.getMarkedDamage()).isZero();
    }

    private Permanent blockThornElemental() {
        Permanent thornElemental = harness.addToBattlefieldAndReturn(aiPlayer, new ThornElemental());
        thornElemental.setSummoningSick(false);
        thornElemental.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(defendingPlayer, new GrizzlyBears());
        blocker.setSummoningSick(false);
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        harness.getGameService().declareBlockers(gd, defendingPlayer, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(defendingPlayer.getId()).indexOf(blocker),
                gd.playerBattlefields.get(aiPlayer.getId()).indexOf(thornElemental))));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOfSatisfying(PendingInteraction.CombatDamageAssignment.class, prompt ->
                        assertThat(prompt.asThoughUnblockedAlternative()).isTrue());
        return blocker;
    }

    private void answerDamageAssignment(String difficulty) {
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            engineFor(difficulty).handleEvent(AiDecisionKind.COMBAT_DAMAGE_ASSIGNMENT);

            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
        assertThat(gd.interaction.activeInteraction() instanceof PendingInteraction.CombatDamageAssignment)
                .as("combat damage assignment still pending")
                .isFalse();
    }

    private AiDecisionEngine engineFor(String difficulty) {
        return switch (difficulty) {
            case "easy" -> new EasyAiDecisionEngine(gd.id, aiPlayer, harness.getGameRegistry(),
                    harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                    harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                    harness.getCastingCostService(), harness.getCastingPermissionService(),
                    harness.getTargetValidationService(), harness.getTargetLegalityService());
            case "medium" -> new MediumAiDecisionEngine(gd.id, aiPlayer, harness.getGameRegistry(),
                    harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                    harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                    harness.getCastingCostService(), harness.getCastingPermissionService(),
                    harness.getTargetValidationService(), harness.getTargetLegalityService());
            default -> new HardAiDecisionEngine(gd.id, aiPlayer, harness.getGameRegistry(),
                    harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                    harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                    harness.getCastingCostService(), harness.getCastingPermissionService(),
                    harness.getTargetValidationService(), harness.getTargetLegalityService());
        };
    }
}
