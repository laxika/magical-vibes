package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.ai.interaction.AiInteractionStrategies;
import com.github.laxika.magicalvibes.ai.interaction.AiInteractionContext;
import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.MCTSEngine;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.DelayedPermanentMoves;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.cards.w.WintersChill;
import com.github.laxika.magicalvibes.cards.w.WhirlwindDenial;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredIsland;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.f.ForbiddenRitual;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.t.TormentOfScarabs;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.r.RottenmouthViper;
import com.github.laxika.magicalvibes.cards.t.TormentOfHailfire;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** How the AI answers an "unless" payment that can be made in more than one way, and one for a spell. */
@DisplayName("AI answers to an unless payment")
class UnlessAlternativeRansomAiTest extends HardAiDecisionEngineTestSupport {

    @Test
    @DisplayName("Torment of Scarabs: the hard AI keeps its Serra Angel and discards a card instead")
    void hardAiPicksTheWayWorthMost() {
        HardAiDecisionEngine ai = createHardAi(player2);
        Permanent curse = harness.addToBattlefieldAndReturn(player1, new TormentOfScarabs());
        curse.setAttachedTo(player2.getId());
        harness.addToBattlefield(player2, new SerraAngel());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.setLife(player2, 20);

        if (!player2.getId().equals(gd.activePlayerId)) {
            harness.beginLaterTurn();
        }
        harness.performUntapStep(player2);
        harness.forceStep(TurnStep.UNTAP);
        harness.clearPriorityPassed();
        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);
        harness.passBothPriorities();
        gd.status = GameStatus.RUNNING;
        answerEverything(ai);

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Serra Angel"));
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Winter's Chill: the hard AI taps its lands and pays {2} for its attacking Serra Angel")
    void hardAiTapsForTheWayItPicks() {
        HardAiDecisionEngine ai = createHardAi(player2);
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        harness.addToBattlefield(player2, new Plains());
        harness.addToBattlefield(player2, new Plains());
        harness.addToBattlefield(player1, new SnowCoveredIsland());
        harness.setHand(player2, List.of());
        angel.setSummoningSick(false);
        angel.setAttacking(true);
        angel.setAttackTarget(player1.getId());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.setHand(player1, List.of(new WintersChill()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castInstantForX(player1, 0, 1, List.of(angel.getId()));
        harness.passBothPriorities();
        gd.status = GameStatus.RUNNING;
        assertThat(harness.optionLabels(player2)).containsExactly("Pay {2}", "Pay {1}", "Don't pay");

        answerEverything(ai);

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Plains"))
                .allMatch(Permanent::isTapped);
        assertThat(DelayedPermanentMoves.waiting(gd)).isEmpty();
    }

    @Test
    @DisplayName("Whirlwind Denial: the hard AI pays {4} to keep its Serra Angel spell")
    void hardAiPaysForItsSpell() {
        HardAiDecisionEngine ai = createHardAi(player2);
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player2, new Plains());
        }
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new SerraAngel()));
        harness.addMana(player2, ManaColor.WHITE, 5);
        harness.castCreature(player2, 0);
        harness.setHand(player1, List.of(new WhirlwindDenial()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.passPriority(player2);
        harness.castInstant(player1, 0);
        harness.passBothPriorities();
        gd.status = GameStatus.RUNNING;
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();

        answerEverything(ai);

        assertThat(gd.stack).singleElement()
                .satisfies(spell -> assertThat(spell.getCard().getName()).isEqualTo("Serra Angel"));
        assertThat(gd.playerBattlefields.get(player2.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Forbidden Ritual: the easy AI doesn't sacrifice its whole board to repeat the process")
    void easyAiDoesNotRepeatAnyNumberOfTimes() throws Exception {
        harness.addToBattlefield(player2, new SerraAngel());
        harness.addToBattlefield(player2, new Plains());
        harness.addToBattlefield(player2, new Plains());
        harness.setHand(player1, List.of());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new ForbiddenRitual()));
        harness.addMana(player2, ManaColor.BLACK, 4);
        harness.castAndResolveSorcery(player2, 0, player1.getId());
        harness.handleMultiplePermanentsChosen(player2, List.of(harness.getPermanentId(player2, "Plains")));
        gd.status = GameStatus.RUNNING;
        PendingInteraction.MayAbilityChoice asked =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        AiGameActions gameActions = mock(AiGameActions.class);

        AiInteractionStrategies.forInteraction(asked).answer(asked, new AiInteractionContext(gd, gd.id,
                player2.getId(), harness.getGameQueryService(), gameActions));

        verify(gameActions).answerInteraction(new InteractionAnswer.MayAbilityChosen(false));
    }

    @Test
    @DisplayName("Torment of Hailfire with X = 10: the hard AI answers at most two questions for each time, and the spell ends")
    void hardAiGetsThroughARepeatedPenalty() {
        HardAiDecisionEngine ai = createHardAi(player2);
        tenTimesTorment(40);

        assertThat(answersUntilDone(ai)).isBetween(1, 20);

        harness.assertInGraveyard(player1, "Torment of Hailfire");
        // What a payment saves is 3 life; a card costs the AI less than that and its Angel more.
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertOnBattlefield(player2, "Serra Angel");
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Torment of Hailfire with X = 10: the easy AI loses life it can spare, then its cards, then its permanents")
    void easyAiGetsThroughARepeatedPenalty() {
        EasyAiDecisionEngine ai = createEasyAi(player2);
        tenTimesTorment(12);

        assertThat(answersUntilDone(ai)).isBetween(1, 20);

        harness.assertInGraveyard(player1, "Torment of Hailfire");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Rottenmouth Viper with five counters: the hard AI answers at most two questions for each, then all of it happens")
    void hardAiGetsThroughEveryCounter() {
        HardAiDecisionEngine ai = createHardAi(player2);
        Permanent viper = harness.addToBattlefieldAndReturn(player1, new RottenmouthViper());
        viper.setCounterCount(CounterType.BLIGHT, 4);
        viper.setSummoningSick(false);
        harness.addToBattlefield(player2, new SerraAngel());
        harness.setHand(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setLife(player2, 40);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            harness.getGameService().declareAttackers(gd, harness.senderFor(player1), List.of(0), null, null);
            harness.passBothPriorities();
            gd.status = GameStatus.RUNNING;

            assertThat(answersUntilDone(ai)).isBetween(1, 10);
        });

        harness.assertOnBattlefield(player2, "Serra Angel");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertLife(player2, 28);
    }

    @Test
    @DisplayName("The hard AI looks ahead through its own Torment of Hailfire and finishes its decision")
    void hardAiSimulatesItsOwnRepeatedPenalty() {
        HardAiDecisionEngine ai = createHardAi(player1, 15);
        MCTSEngine search = new MCTSEngine(HeadlessSimulationContext.getSimulator(), 42L, 15);
        ai.setMctsEngine(search);
        pinLibrariesAndHands();
        for (int i = 0; i < 12; i++) {
            harness.addToBattlefield(player1, new Swamp());
        }
        harness.addToBattlefield(player2, new SerraAngel());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        giveAiPriority(player1);

        assertTimeoutPreemptively(Duration.ofMinutes(3), () -> ai.handleEvent(AiDecisionKind.GAME_STATE));

        // Whether it casts the spell now or passes, to cast it after combat, is a close call the seed decides.
        assertThat(search.getLastSearchIterations()).isEqualTo(15);
        assertThat(search.getLastSearchFailures()).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack.size() == 1 || gd.priorityPassedBy.contains(player1.getId())).isTrue();
    }

    private void tenTimesTorment(int life) {
        harness.addToBattlefield(player2, new SerraAngel());
        harness.setHand(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setLife(player2, life);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new TormentOfHailfire()));
        harness.addMana(player1, ManaColor.BLACK, 12);
        harness.castSorcery(player1, 0, 10);
        harness.passBothPriorities();
        gd.status = GameStatus.RUNNING;
    }

    private EasyAiDecisionEngine createEasyAi(Player aiPlayer) {
        harness.getSessionManager().registerPlayer(new FakeConnection("ai-easy-test"), aiPlayer.getId(),
                aiPlayer.getUsername());
        return new EasyAiDecisionEngine(gd.id, aiPlayer, harness.getGameRegistry(), harness.getGameService(),
                harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                harness.getCastingPermissionService(), harness.getTargetValidationService(),
                harness.getTargetLegalityService());
    }

    /** How many answers {@code ai} gives until nothing is asked, at most 100. */
    private int answersUntilDone(AiDecisionEngine ai) {
        int answers = 0;
        while (gd.interaction.activeInteraction() != null && answers < 100) {
            ai.handleEvent(AiDecisionKind.INTERACTION);
            answers++;
        }
        return answers;
    }

    private void answerEverything(HardAiDecisionEngine ai) {
        for (int answers = 0; answers < 5 && gd.interaction.activeInteraction() != null; answers++) {
            ai.handleEvent(AiDecisionKind.INTERACTION);
        }
    }
}
