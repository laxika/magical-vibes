package com.github.laxika.magicalvibes.service.turn;

import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.cast.ActiveStaticEffectStubs;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.rules.CombatHistory;
import com.github.laxika.magicalvibes.model.CombatDamageState;
import com.github.laxika.magicalvibes.model.rules.CastHistory;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.rules.TurnHistory;
import com.github.laxika.magicalvibes.testutil.DamageHistoryFixtures;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.model.rules.LifeEvent;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.model.rules.DepartureHistory;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures;
import com.github.laxika.magicalvibes.model.effect.SkipStepOrPhaseKind;
import com.github.laxika.magicalvibes.model.effect.SkipKind;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.rules.EntryHistory;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.GameLogService;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.UginNexusReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.SkipAllExtraTurnsReplacementEffect;
import com.github.laxika.magicalvibes.model.event.GameEventAudience;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.service.combat.CombatResult;
import com.github.laxika.magicalvibes.service.combat.CombatService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static com.github.laxika.magicalvibes.testutil.ExtraTurnFixtures.extraTurnPlayers;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.enteredEarlierThisTurn;

@ExtendWith(MockitoExtension.class)
class TurnProgressionServiceTest {

    @Mock private CombatService combatService;
    @Mock private GameLogService gameLogService;
    @Mock private PlayerInputService playerInputService;
    @Mock private TurnCleanupService turnCleanupService;
    @Mock private UntapStepService untapStepService;
    @Mock private StepTriggerService stepTriggerService;
    @Mock private AutoPassService autoPassService;
    @Mock private GameMutationCoordinator mutationCoordinator;
    @Mock private com.github.laxika.magicalvibes.service.battlefield.GameQueryService gameQueryService;

    @InjectMocks
    private TurnProgressionService turnProgressionService;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        ActiveStaticEffectStubs.stub(gameQueryService, org.mockito.Mockito.mock(ConditionEvaluationService.class));
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.activePlayerId = player1Id;
        gd.status = GameStatus.RUNNING;
        gd.turnNumber = 1;
        org.mockito.Mockito.lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<java.util.function.Supplier<?>>getArgument(1).get());
    }

    private void addCardsToHand(UUID playerId, int count) {
        List<Card> hand = gd.playerHands.get(playerId);
        for (int i = 0; i < count; i++) {
            hand.add(new Card());
        }
    }

    @Test
    @DisplayName("The turn's own combat follows a combat and main phase added after the precombat main phase")
    void resumesOriginalCombatAfterTheInsertedMainPhase() {
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        PhaseFixtures.addCombatMainPhasePairs(gd, 1);
        turnProgressionService.advanceStep(gd);
        gd.currentStep = TurnStep.END_OF_COMBAT;
        turnProgressionService.advanceStep(gd);
        assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);

        turnProgressionService.advanceStep(gd);

        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
        assertThat(PhaseFixtures.upcomingPhases(gd)).containsExactly(TurnStep.POSTCOMBAT_MAIN, TurnStep.END_STEP);
    }

    @Test
    void skipsAllCombatsWhileTheEffectIsInForce() {
        FloatingCombatRules.skipThisTurn(gd, gd.activePlayerId, SkipStepOrPhaseKind.COMBAT_PHASE);

        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        turnProgressionService.advanceStep(gd);
        assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);

        PhaseFixtures.addCombatMainPhasePairs(gd, 1);
        turnProgressionService.advanceStep(gd);
        assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
    }

    private PendingMayAbility newMayAbility() {
        return new PendingMayAbility(new Card(), player1Id, List.of(), GameText.plain("Test may ability"));
    }

    private Card newNamedCard() {
        Card card = new Card();
        card.setName("Test Spell");
        return card;
    }

    // =========================================================================
    // advanceStep
    // =========================================================================

    @Nested
    @DisplayName("advanceStep")
    class AdvanceStep {

        @Test
        @DisplayName("Advances from UPKEEP to DRAW and triggers draw step")
        void advancesFromUpkeepToDraw() {
            gd.currentStep = TurnStep.UPKEEP;

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.DRAW);
            verify(stepTriggerService).handleDrawStep(gd);
        }

        @Test
        @DisplayName("Advances from DRAW to PRECOMBAT_MAIN and triggers precombat main triggers")
        void advancesFromDrawToPrecombatMain() {
            gd.currentStep = TurnStep.DRAW;

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.PRECOMBAT_MAIN);
            verify(stepTriggerService).handlePrecombatMainTriggers(gd);
        }

        @Test
        @DisplayName("Advances to UPKEEP and triggers upkeep triggers")
        void advancesToUpkeepAndTriggers() {
            gd.currentStep = TurnStep.UNTAP;

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.UPKEEP);
            verify(stepTriggerService).handleUpkeepTriggers(gd);
        }

        @Test
        @DisplayName("Advances to DECLARE_ATTACKERS and handles declare attackers step")
        void advancesToDeclareAttackers() {
            gd.currentStep = TurnStep.BEGINNING_OF_COMBAT;

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.DECLARE_ATTACKERS);
            verify(combatService).handleDeclareAttackersStep(gd);
        }

        @Test
        @DisplayName("Advances to DECLARE_BLOCKERS and handles declare blockers step")
        void advancesToDeclareBlockers() {
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;
            when(combatService.getAttackingCreatureIndices(gd, player1Id)).thenReturn(List.of(0));
            when(combatService.handleDeclareBlockersStep(gd)).thenReturn(CombatResult.DONE);

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.DECLARE_BLOCKERS);
            verify(combatService).handleDeclareBlockersStep(gd);
        }

        @Test
        @DisplayName("Advances to COMBAT_DAMAGE and resolves combat damage")
        void advancesToCombatDamage() {
            gd.currentStep = TurnStep.DECLARE_BLOCKERS;
            when(combatService.resolveCombatDamage(gd)).thenReturn(CombatResult.DONE);

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.COMBAT_DAMAGE);
            verify(combatService).resolveCombatDamage(gd);
        }

        @Test
        @DisplayName("Advances to END_OF_COMBAT while retaining combat state for its triggers")
        void advancesToEndOfCombat() {
            gd.currentStep = TurnStep.COMBAT_DAMAGE;

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.END_OF_COMBAT);
            verify(combatService, never()).clearCombatState(gd);
        }

        @Test
        @DisplayName("Advances to END_STEP and triggers end step triggers")
        void advancesToEndStep() {
            gd.currentStep = TurnStep.POSTCOMBAT_MAIN;

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
            verify(stepTriggerService).handleEndStepTriggers(gd);
        }

        @Test
        @DisplayName("Clears priority passed on each advance")
        void clearsPriorityPassed() {
            gd.currentStep = TurnStep.UPKEEP;
            gd.priorityPassedBy.add(player1Id);
            gd.priorityPassedBy.add(player2Id);

            turnProgressionService.advanceStep(gd);

            assertThat(gd.priorityPassedBy).isEmpty();
        }

        @Test
        @DisplayName("Drains mana pools on each advance")
        void drainsManaPoolsOnAdvance() {
            gd.currentStep = TurnStep.UPKEEP;

            turnProgressionService.advanceStep(gd);

            verify(turnCleanupService).drainManaPools(gd);
        }

        @Test
        @DisplayName("Logs and broadcasts on each advance")
        void logsAndBroadcasts() {
            gd.currentStep = TurnStep.UPKEEP;

            turnProgressionService.advanceStep(gd);

            verify(gameLogService).append(eq(gd), eq(GameLog.text("Step: Draw")));
            verifyStateInvalidated();
        }

        @Test
        @DisplayName("Does not proceed after game is FINISHED")
        void doesNotProceedAfterFinished() {
            gd.currentStep = TurnStep.UPKEEP;
            // Simulate game ending during broadcast
            doAnswer(inv -> { gd.status = GameStatus.FINISHED; return null; })
                    .when(mutationCoordinator).emit(
                            eq(gd), any(GameEventFact.StateInvalidated.class),
                            eq(GameEventAudience.allPlayers()));

            turnProgressionService.advanceStep(gd);

            verify(stepTriggerService, never()).handleDrawStep(gd);
        }

        @Test
        @DisplayName("Entering BEGINNING_OF_COMBAT begins the combat phase")
        void beginsCombatPhaseOnEnteringCombat() {
            gd.currentStep = TurnStep.PRECOMBAT_MAIN;

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
            verify(stepTriggerService).handleBeginningOfCombatTriggers(gd);
        }

        @Test
        @DisplayName("Without a queued combat-only phase, END_OF_COMBAT advances to the postcombat main phase")
        void endOfCombatAdvancesToPostcombatMainByDefault() {
            gd.currentStep = TurnStep.END_OF_COMBAT;

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
            verify(combatService).clearCombatState(gd);
            verify(stepTriggerService).handlePostcombatMainTriggers(gd);
        }

        @Test
        @DisplayName("A queued combat-only phase (Finest Hour) loops END_OF_COMBAT back to BEGINNING_OF_COMBAT")
        void additionalCombatPhaseOnlyLoopsStraightBackToCombat() {
            gd.currentStep = TurnStep.END_OF_COMBAT;
            PhaseFixtures.addCombatPhases(gd, 1);

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
            assertThat(PhaseFixtures.addedCombatPhases(gd)).isEqualTo(0);
        }
    }

    // =========================================================================
    // advanceStep — CR 508.8 skip empty combat
    // =========================================================================

    @Nested
    @DisplayName("advanceStep — skip empty combat (CR 508.8)")
    class SkipEmptyCombat {

        @Test
        @DisplayName("Skips to END_OF_COMBAT when no creatures are attacking")
        void skipsToEndOfCombatWhenNoAttackers() {
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;
            when(combatService.getAttackingCreatureIndices(gd, player1Id)).thenReturn(List.of());

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.END_OF_COMBAT);
            verify(combatService, never()).clearCombatState(gd);
            verify(combatService, never()).handleDeclareBlockersStep(any());
        }

        @Test
        @DisplayName("A combat phase that has begun can no longer be skipped, so its end of combat step comes and ends it (CR 614.10)")
        void combatThatHasBegunIsNotSkipped() {
            PhaseFixtures.begin(gd, StepTrigger.Moment.BEGINNING_OF_COMBAT);
            UUID attackerId = UUID.randomUUID();
            CombatHistoryFixtures.attackedWithIds(gd, player1Id, attackerId);
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;
            when(combatService.getAttackingCreatureIndices(gd, player1Id)).thenReturn(List.of());
            FloatingCombatRules.skipThisTurn(gd, player1Id, SkipStepOrPhaseKind.COMBAT_PHASE);

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.END_OF_COMBAT);
            verify(stepTriggerService).handleEndOfCombatTriggers(gd);
            assertThat(CombatHistory.attacked(gd.turnHistory(), attackerId)).isTrue();

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
            verify(combatService).clearCombatState(gd);
            assertThat(CombatHistory.attacked(gd.turnHistory(), attackerId)).isFalse();
        }

        @Test
        @DisplayName("Proceeds to DECLARE_BLOCKERS when attackers are present")
        void proceedsToDeclareBlockersWhenAttackersPresent() {
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;
            when(combatService.getAttackingCreatureIndices(gd, player1Id)).thenReturn(List.of(0));
            when(combatService.handleDeclareBlockersStep(gd)).thenReturn(CombatResult.DONE);

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.DECLARE_BLOCKERS);
        }
    }

    // =========================================================================
    // advanceStep — additional combat phases
    // =========================================================================

    @Nested
    @DisplayName("advanceStep — additional combat/main phase pairs")
    class AdditionalCombatPhases {

        @Test
        @DisplayName("Phases added after the same phase and after an added one come in the order of CR 500.8")
        void addedPhasesComeMostRecentFirst() {
            gd.currentStep = TurnStep.POSTCOMBAT_MAIN;
            PhaseFixtures.addCombatMainPhasePairs(gd, 1);
            PhaseFixtures.addCombatPhases(gd, 2);

            turnProgressionService.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
            PhaseFixtures.addUpkeepSteps(gd, 1);

            gd.currentStep = TurnStep.END_OF_COMBAT;
            turnProgressionService.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.UPKEEP);

            turnProgressionService.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
            gd.currentStep = TurnStep.END_OF_COMBAT;
            turnProgressionService.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
            gd.currentStep = TurnStep.END_OF_COMBAT;
            turnProgressionService.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
            turnProgressionService.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
        }

        @Test
        @DisplayName("Loops back to BEGINNING_OF_COMBAT when an added combat/main phase pair comes next")
        void loopsBackToCombatWhenExtraPairsRemain() {
            gd.currentStep = TurnStep.POSTCOMBAT_MAIN;
            PhaseFixtures.addCombatMainPhasePairs(gd, 1);

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
            assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isEqualTo(0);
        }

        @Test
        @DisplayName("Each added combat/main phase pair is used up once")
        void decrementsExtraPairs() {
            gd.currentStep = TurnStep.POSTCOMBAT_MAIN;
            PhaseFixtures.addCombatMainPhasePairs(gd, 3);

            turnProgressionService.advanceStep(gd);

            assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isEqualTo(2);
        }

        @Test
        @DisplayName("Returns to the normal next phase after postcombat additional combats")
        void returnsToNormalPhaseAfterAdditionalCombatsAfterMain() {
            gd.currentStep = TurnStep.POSTCOMBAT_MAIN;
            PhaseFixtures.addCombatPhases(gd, 2);

            turnProgressionService.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
            assertThat(PhaseFixtures.addedCombatPhases(gd)).isEqualTo(1);

            gd.currentStep = TurnStep.END_OF_COMBAT;
            turnProgressionService.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
            assertThat(PhaseFixtures.addedCombatPhases(gd)).isZero();

            gd.currentStep = TurnStep.END_OF_COMBAT;
            turnProgressionService.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
        }

        @Test
        @DisplayName("Advances to END_STEP normally when no phase was added")
        void advancesToEndStepWhenNoExtraPairs() {
            gd.currentStep = TurnStep.POSTCOMBAT_MAIN;

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
        }
    }

    @Nested
    @DisplayName("advanceStep — additional end steps")
    class AdditionalEndSteps {

        @Test
        @DisplayName("Returns to END_STEP before cleanup when an additional end step is pending")
        void returnsToEndStepWhenAdditionalEndStepIsPending() {
            gd.currentStep = TurnStep.END_STEP;
            gd.turnRecords.upcomingPhases.addAfterThisStep(TurnStep.END_STEP);

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
            verify(stepTriggerService).handleEndStepTriggers(gd);
            assertThat(gd.turnRecords.upcomingPhases.addedSteps()).isEmpty();

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.CLEANUP);
        }
    }

    @Nested
    @DisplayName("advanceStep — additional upkeep steps")
    class AdditionalUpkeepSteps {

        @Test
        @DisplayName("Steps added after the upkeep come before the draw step")
        void addedUpkeepsComeBeforeTheDrawStep() {
            gd.currentStep = TurnStep.UPKEEP;
            gd.turnRecords.upcomingPhases.addAfterThisStep(TurnStep.UPKEEP);
            gd.turnRecords.upcomingPhases.addAfterThisStep(TurnStep.UPKEEP);

            for (int i = 0; i < 2; i++) {
                turnProgressionService.advanceStep(gd);
                assertThat(gd.currentStep).isEqualTo(TurnStep.UPKEEP);
            }
            turnProgressionService.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.DRAW);
        }

        @Test
        @DisplayName("An upkeep step added after the draw step is followed by the main phase, not another draw step")
        void upkeepAddedAfterTheDrawStep() {
            gd.currentStep = TurnStep.DRAW;
            gd.turnRecords.upcomingPhases.addAfterThisStep(TurnStep.UPKEEP);

            turnProgressionService.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.UPKEEP);
            turnProgressionService.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.PRECOMBAT_MAIN);
        }

        @Test
        @DisplayName("An upkeep step added in a phase that is only an upkeep comes before the next phase")
        void upkeepAddedInAnAddedUpkeep() {
            gd.currentStep = TurnStep.END_OF_COMBAT;
            PhaseFixtures.addUpkeepSteps(gd, 1);
            turnProgressionService.advanceStep(gd);
            gd.turnRecords.upcomingPhases.addAfterThisStep(TurnStep.UPKEEP);

            turnProgressionService.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.UPKEEP);
            turnProgressionService.advanceStep(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
        }

        @Test
        @DisplayName("Ending the turn drops the steps added after the current one")
        void endingTheTurnDropsAddedSteps() {
            gd.currentStep = TurnStep.END_STEP;
            gd.turnRecords.upcomingPhases.addAfterThisStep(TurnStep.END_STEP);

            gd.turnRecords.upcomingPhases.skipThroughEndingPhase(player1Id);

            assertThat(gd.turnRecords.upcomingPhases.addedSteps()).isEmpty();
        }
    }

    // =========================================================================
    // advanceStep — CLEANUP step
    // =========================================================================

    @Nested
    @DisplayName("advanceStep — cleanup step")
    class CleanupStep {

        @Test
        @DisplayName("Another cleanup step follows one in which players got priority, and then the turn ends (CR 514.3a)")
        void anotherCleanupStepFollowsOneThatGavePriority() {
            gd.currentStep = TurnStep.CLEANUP;
            gd.turnRecords.cleanupStepGivesPriority = true;
            when(turnCleanupService.getMaxHandSize(gd, player1Id)).thenReturn(7);

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.CLEANUP);
            assertThat(gd.activePlayerId).isEqualTo(player1Id);
            assertThat(gd.turnRecords.cleanupStepGivesPriority).isFalse();
            verify(turnCleanupService).applyCleanupResets(gd);

            turnProgressionService.advanceStep(gd);

            assertThat(gd.activePlayerId).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("Triggers discard when hand exceeds max hand size")
        void triggersDiscardWhenHandExceedsMax() {
            gd.currentStep = TurnStep.END_STEP;
            // Put 9 cards in active player's hand (max is 7)
            addCardsToHand(player1Id, 9);
            when(turnCleanupService.getMaxHandSize(gd, player1Id)).thenReturn(7);
            when(turnCleanupService.hasNoMaximumHandSize(gd, player1Id)).thenReturn(false);

            turnProgressionService.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.CLEANUP);
            assertThat(gd.turnRecords.cleanupDiscardPending).isTrue();
            assertThat(gd.discardCausedByOpponent).isFalse();
            verify(playerInputService).beginDiscardChoice(eq(gd), eq(player1Id), anyInt());
        }

        @Test
        @DisplayName("Does not trigger discard when hand is within max hand size")
        void noDiscardWhenHandWithinMax() {
            gd.currentStep = TurnStep.END_STEP;
            // Put 5 cards in hand (below max of 7)
            addCardsToHand(player1Id, 5);
            when(turnCleanupService.getMaxHandSize(gd, player1Id)).thenReturn(7);

            turnProgressionService.advanceStep(gd);

            assertThat(gd.turnRecords.cleanupDiscardPending).isFalse();
            verify(playerInputService, never()).beginDiscardChoice(any(), any(), anyInt());
            verify(turnCleanupService).applyCleanupResets(gd);
        }

        @Test
        @DisplayName("Does not trigger discard when player has no maximum hand size")
        void noDiscardWhenNoMaxHandSize() {
            gd.currentStep = TurnStep.END_STEP;
            addCardsToHand(player1Id, 20);
            when(turnCleanupService.getMaxHandSize(gd, player1Id)).thenReturn(7);
            when(turnCleanupService.hasNoMaximumHandSize(gd, player1Id)).thenReturn(true);

            turnProgressionService.advanceStep(gd);

            assertThat(gd.turnRecords.cleanupDiscardPending).isFalse();
            verify(playerInputService, never()).beginDiscardChoice(any(), any(), anyInt());
            verify(turnCleanupService).applyCleanupResets(gd);
        }

        @Test
        @DisplayName("Applies cleanup resets when no discard needed (CR 514.2)")
        void appliesCleanupResetsWhenNoDiscard() {
            gd.currentStep = TurnStep.END_STEP;
            // Empty hand — no discard needed
            when(turnCleanupService.getMaxHandSize(gd, player1Id)).thenReturn(7);

            turnProgressionService.advanceStep(gd);

            verify(turnCleanupService).applyCleanupResets(gd);
        }

        @Test
        @DisplayName("Max hand size is clamped to at least 0")
        void maxHandSizeClampedToZero() {
            gd.currentStep = TurnStep.END_STEP;
            // 1 card in hand, max hand size returned as -2 (should be clamped to 0)
            addCardsToHand(player1Id, 1);
            when(turnCleanupService.getMaxHandSize(gd, player1Id)).thenReturn(-2);
            when(turnCleanupService.hasNoMaximumHandSize(gd, player1Id)).thenReturn(false);

            turnProgressionService.advanceStep(gd);

            // With 1 card and max 0, discard count = 1
            assertThat(gd.turnRecords.cleanupDiscardPending).isTrue();
            verify(playerInputService).beginDiscardChoice(eq(gd), eq(player1Id), anyInt());
        }
    }

    // =========================================================================
    // advanceTurn
    // =========================================================================

    @Nested
    @DisplayName("advanceTurn")
    class AdvanceTurn {

        @Test
        @DisplayName("A queued skip of the next untap step waits while a static ability already skips the step (CR 614.10a)")
        void queuedUntapSkipWaitsForAStepNothingElseSkips() {
            gd.addFloatingEffect(com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect.onPlayer("Test",
                    null, player1Id, new com.github.laxika.magicalvibes.model.effect.SkipNextEffect(
                            com.github.laxika.magicalvibes.model.effect.SkipKind.UNTAP_STEP), player2Id,
                    com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT));
            when(untapStepService.playersSkipUntapStepApplies(gd)).thenReturn(true);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.activePlayerId).isEqualTo(player2Id);
            assertThat(FloatingCombatRules.skipNextCount(gd, player2Id, com.github.laxika.magicalvibes.model.effect.SkipKind.UNTAP_STEP))
                    .isEqualTo(1);

            gd.activePlayerId = player1Id;
            when(untapStepService.playersSkipUntapStepApplies(gd)).thenReturn(false);
            turnProgressionService.advanceTurn(gd);

            assertThat(FloatingCombatRules.skipNextCount(gd, player2Id, com.github.laxika.magicalvibes.model.effect.SkipKind.UNTAP_STEP))
                    .isZero();
            assertThat(gd.turnRecords.untapStepSkipped).isTrue();
        }

        /**
         * Ends the "until end of turn" floating effects, as the duration clock does at the cleanup step (CR 514.2);
         * this test's services are mocked, so no cleanup step runs between the turns it advances.
         */
        private void endTurnEffectsAsTheCleanupStepDoes() {
            gd.expireFloatingEffects(effect -> Duration.UNTIL_END_OF_TURN.equals(effect.duration()));
        }

        @Test
        void extraTurnRestrictionsStayWithTheirQueuedTurn() {
            gd.addExtraTurn(player1Id, false, false, true);
            gd.addExtraTurn(player1Id, false, true, false);
            gd.addExtraTurn(player1Id);

            turnProgressionService.advanceTurn(gd);
            assertThat(gd.powerUpAbilitiesCantBeActivatedThisTurn()).isFalse();
            assertThat(gd.damageCantBePreventedThisTurn()).isFalse();

            turnProgressionService.advanceTurn(gd);
            assertThat(gd.powerUpAbilitiesCantBeActivatedThisTurn()).isFalse();
            assertThat(gd.damageCantBePreventedThisTurn()).isTrue();

            endTurnEffectsAsTheCleanupStepDoes();
            turnProgressionService.advanceTurn(gd);
            assertThat(gd.powerUpAbilitiesCantBeActivatedThisTurn()).isTrue();
            assertThat(gd.damageCantBePreventedThisTurn()).isFalse();

            endTurnEffectsAsTheCleanupStepDoes();
            turnProgressionService.advanceTurn(gd);
            assertThat(gd.powerUpAbilitiesCantBeActivatedThisTurn()).isFalse();
            assertThat(gd.damageCantBePreventedThisTurn()).isFalse();
        }

        @Test
        @DisplayName("Switches active player to the other player")
        void switchesActivePlayer() {
            gd.activePlayerId = player1Id;

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.activePlayerId).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("Uses extra turn queue when available")
        void usesExtraTurnQueue() {
            gd.activePlayerId = player1Id;
            gd.addExtraTurn(player1Id);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.activePlayerId).isEqualTo(player1Id);
            assertThat(gd.extraTurns).isEmpty();
        }

        @Test
        @DisplayName("Skips a queued extra turn while a Nexus replacement remains on the battlefield")
        void skipsExtraTurnWithNexusReplacement() {
            Card nexus = new Card();
            nexus.addStaticEffect(new UginNexusReplacementEffect());
            gd.playerBattlefields.get(player1Id).add(new Permanent(nexus));
            gd.addExtraTurn(player1Id);
            int turnBefore = gd.turnNumber;

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.activePlayerId).isEqualTo(player2Id);
            assertThat(gd.extraTurns).isEmpty();
            assertThat(gd.turnNumber).isEqualTo(turnBefore + 1);
        }

        @Test
        @DisplayName("A waiting skip is used up by an extra turn that is skipped anyway")
        void waitingSkipIsUsedUpByAnExtraTurnSkippedAnyway() {
            Card nexus = new Card();
            nexus.addStaticEffect(new UginNexusReplacementEffect());
            gd.playerBattlefields.get(player1Id).add(new Permanent(nexus));
            gd.addExtraTurn(player2Id);
            FloatingCombatRules.skipNext(gd, player2Id, SkipKind.TURN, 1);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.activePlayerId).isEqualTo(player2Id);
            assertThat(gd.isExtraTurn()).isFalse();
            assertThat(FloatingCombatRules.skipNextCount(gd, player2Id, SkipKind.TURN)).isZero();
        }

        @Test
        @DisplayName("Skips an opponent's extra turn with an opponent-only replacement")
        void skipsOpponentsExtraTurnWithOpponentOnlyReplacement() {
            Card stranglehold = new Card();
            stranglehold.addStaticEffect(SkipAllExtraTurnsReplacementEffect.opponents());
            gd.playerBattlefields.get(player1Id).add(new Permanent(stranglehold));
            gd.addExtraTurn(player2Id);
            int turnBefore = gd.turnNumber;

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.activePlayerId).isEqualTo(player2Id);
            assertThat(gd.extraTurns).isEmpty();
            assertThat(gd.turnNumber).isEqualTo(turnBefore + 1);
        }

        @Test
        @DisplayName("Does not skip the controller's extra turn with an opponent-only replacement")
        void doesNotSkipControllersExtraTurnWithOpponentOnlyReplacement() {
            Card stranglehold = new Card();
            stranglehold.addStaticEffect(SkipAllExtraTurnsReplacementEffect.opponents());
            gd.playerBattlefields.get(player1Id).add(new Permanent(stranglehold));
            gd.addExtraTurn(player1Id);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.activePlayerId).isEqualTo(player1Id);
            assertThat(gd.extraTurns).isEmpty();
        }

        @Test
        @DisplayName("Increments turn number")
        void incrementsTurnNumber() {
            gd.turnNumber = 5;

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.turnNumber).isEqualTo(6);
        }

        @Test
        @DisplayName("Increments the new active player's own turn count")
        void incrementsTurnsTakenForNewActivePlayer() {
            gd.turnsTakenByPlayer.put(player1Id, 1);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.turnsTakenByPlayer.get(player2Id)).isEqualTo(1);
            assertThat(gd.turnsTakenByPlayer.get(player1Id)).isEqualTo(1);
        }

        @Test
        @DisplayName("An extra turn counts toward its taker's own turn count")
        void extraTurnCountsTowardTurnsTaken() {
            gd.turnsTakenByPlayer.put(player1Id, 2);
            gd.addExtraTurn(player1Id);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.activePlayerId).isEqualTo(player1Id);
            assertThat(gd.turnsTakenByPlayer.get(player1Id)).isEqualTo(3);
        }

        @Test
        @DisplayName("Skips a queued next turn and advances to the following player")
        void skipsQueuedNextTurn() {
            gd.activePlayerId = player1Id;
            FloatingCombatRules.skipNext(gd, player2Id, SkipKind.TURN, 1);
            gd.turnsTakenByPlayer.put(player1Id, 1);
            gd.turnsTakenByPlayer.put(player2Id, 1);
            int turnBefore = gd.turnNumber;

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.activePlayerId).isEqualTo(player1Id);
            assertThat(FloatingCombatRules.skipNextCount(gd, player2Id, SkipKind.TURN)).isEqualTo(0);
            assertThat(gd.turnsTakenByPlayer.get(player2Id)).isEqualTo(1);
            assertThat(gd.turnsTakenByPlayer.get(player1Id)).isEqualTo(2);
            assertThat(gd.turnNumber).isEqualTo(turnBefore + 1);
        }

        @Test
        @DisplayName("A skipped turn is not the turn before the one that begins, nor its player's last turn")
        void skippedTurnIsNotTheLastTurn() {
            gd.activePlayerId = player1Id;
            Permanent attackedInPlayer2sLastTurn = new Permanent(new Card());
            LastTurnFixtures.attacked(gd, player2Id, player1Id, attackedInPlayer2sLastTurn);
            gd.playerBattlefields.get(player2Id).add(attackedInPlayer2sLastTurn);
            FloatingCombatRules.skipNext(gd, player2Id, SkipKind.TURN, 1);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.activePlayerId).isEqualTo(player1Id);
            assertThat(gd.previousTurnActivePlayerId).isEqualTo(player1Id);
            assertThat(AttackHistory.creatureAttacked(gd.pastTurns.lastTurnOf(player2Id),
                    attackedInPlayer2sLastTurn.getId())).isTrue();
        }

        @Test
        @DisplayName("The most recently created extra turn is taken first, and the normal turn order goes on after them")
        void mostRecentExtraTurnFirst() {
            gd.activePlayerId = player1Id;
            gd.addExtraTurn(player1Id);
            gd.addExtraTurn(player2Id);

            turnProgressionService.advanceTurn(gd);
            assertThat(gd.activePlayerId).isEqualTo(player2Id);
            turnProgressionService.advanceTurn(gd);
            assertThat(gd.activePlayerId).isEqualTo(player1Id);
            assertThat(gd.isExtraTurn()).isTrue();
            turnProgressionService.advanceTurn(gd);
            assertThat(gd.activePlayerId).isEqualTo(player2Id);
            assertThat(gd.isExtraTurn()).isFalse();
        }

        @Test
        @DisplayName("What an extra turn brings with it does not carry over to another turn when it is skipped")
        void skippedExtraTurnTakesItsRidersAlong() {
            gd.activePlayerId = player1Id;
            FloatingCombatRules.skipNext(gd, player1Id, SkipKind.TURN, 1);
            gd.addExtraTurn(player1Id, true, true, true);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.activePlayerId).isEqualTo(player2Id);
            assertThat(gd.extraTurns).isEmpty();
            assertThat(gd.isExtraTurn()).isFalse();
            assertThat(gd.turnRecords.untapStepSkipped).isFalse();
            assertThat(gd.damageCantBePreventedThisTurn()).isFalse();
            assertThat(gd.powerUpAbilitiesCantBeActivatedThisTurn()).isFalse();
        }

        @Test
        @DisplayName("Pending Mindslaver waits past a skipped turn")
        void pendingMindslaverWaitsPastSkippedTurn() {
            gd.activePlayerId = player1Id;
            FloatingCombatRules.skipNext(gd, player2Id, SkipKind.TURN, 1);
            gd.controlPlayer("Mindslaver", null, player1Id, player2Id,
                    com.github.laxika.magicalvibes.model.effect.Duration.DURING_AFFECTED_PLAYERS_NEXT_TURN, false);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.activePlayerId).isEqualTo(player1Id);
            assertThat(WaitingEffects.turnControl(gd)).containsEntry(player2Id, player1Id);
            assertThat(gd.mindControlledPlayerId()).isNull();
        }

        @Test
        @DisplayName("Resets current step to UNTAP")
        void resetsCurrentStep() {
            gd.currentStep = TurnStep.CLEANUP;
            // A may-not-untap choice holds the turn in its untap step, where the new turn begins.
            gd.pendingMayAbilities.add(newMayAbility());

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.UNTAP);
        }

        @Test
        @DisplayName("Clears awaiting input")
        void clearsAwaitingInput() {
            gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(gd.activePlayerId));

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
        }

        @Test
        @DisplayName("Clears priority passed set")
        void clearsPriorityPassed() {
            gd.priorityPassedBy.add(player1Id);
            gd.priorityPassedBy.add(player2Id);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.priorityPassedBy).isEmpty();
        }

        @Test
        @DisplayName("Clears per-turn tracking maps")
        void clearsPerTurnTracking() {
            gd.payLandDrop(player1Id);
            castEarlierThisTurn(gd, player1Id, newNamedCard());
            castEarlierThisTurn(gd, player1Id, newNamedCard());
            castEarlierThisTurn(gd, player1Id, newNamedCard());
            CombatHistoryFixtures.attacked(gd, player1Id);
            gd.turnRecords.activatedAbilityUses.put(player1Id, new HashMap<>());
            TurnHistoryFixtures.creaturesDied(gd, player1Id, 2);
            LibraryHistoryFixtures.drew(gd, player1Id, 3);
            LifeHistoryFixtures.gainedLife(gd, player1Id, 4);
            DamageHistoryFixtures.damageBySource(gd, UUID.randomUUID(), 3);
            DamageHistoryFixtures.damageToPlayer(gd, player1Id, 1);
            DamageHistoryFixtures.damageToPermanent(gd, UUID.randomUUID());
            gd.turnRecords.paidSearchTaxPermanentIds.put(player1Id, new HashSet<>());

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.landDropsUsedThisTurn(player1Id)).isZero();
            assertThat(CastHistory.countCast(gd.turnHistory()) == 0).isTrue();
            assertThat(AttackHistory.declarations(gd.turnHistory())).isEmpty();
            assertThat(gd.turnRecords.activatedAbilityUses).isEmpty();
            assertThat(DepartureHistory.creatureDeaths(gd.turnHistory())).isEmpty();
            assertThat(gd.turnHistory().events(LibraryEvent.Drew.class)).isEmpty();
            assertThat(gd.turnHistory().events(LifeEvent.Gained.class)).isEmpty();
            assertThat(DamageHistory.since(gd.turnHistory(), 0)).isEmpty();
            assertThat(DamageHistory.playersDealtDamage(gd.turnHistory(), damage -> true)).isEmpty();
            assertThat(DamageHistory.permanentsDealtDamage(DamageHistory.since(gd.turnHistory(), 0))).isEmpty();
            assertThat(gd.turnRecords.paidSearchTaxPermanentIds).isEmpty();
        }

        @Test
        @DisplayName("Snapshots noncombat damage to players and the names of permanents that dealt them damage")
        void snapshotsDamageToPlayersAsLastTurn() {
            Permanent source = new Permanent(newNamedCard());
            DamageHistoryFixtures.damageToPlayer(gd, player1Id, 2);
            DamageHistoryFixtures.combatDamageToPlayer(gd, player1Id, 5);
            DamageHistoryFixtures.combatDamageToPlayer(gd, source, player2Id, player1Id, 1);
            LastTurnFixtures.noncombatDamage(gd, player2Id, 99);

            turnProgressionService.advanceTurn(gd);

            TurnHistory lastTurn = gd.pastTurns.lastTurn();
            assertThat(DamageHistory.sum(lastTurn, DamageHistory.noncombat().and(DamageHistory.toPlayer(player1Id))))
                    .isEqualTo(2);
            assertThat(DamageHistory.any(lastTurn, DamageHistory.toPlayer(player2Id))).isFalse();
            assertThat(DamageHistory.sourceNames(lastTurn, DamageHistory.toPlayer(player1Id)
                    .and(DamageHistory.byPermanent())))
                    .containsExactly(source.getCard().getName());
        }

        @Test
        @DisplayName("This turn's casts are last turn's once the next turn begins")
        void snapshotsSpellsCastLastTurn() {
            castEarlierThisTurn(gd, player1Id, newNamedCard());
            castEarlierThisTurn(gd, player1Id, newNamedCard());
            castEarlierThisTurn(gd, player2Id, newNamedCard());
            LastTurnFixtures.spellsCast(gd, player1Id, 99); // old data should be replaced

            turnProgressionService.advanceTurn(gd);

            assertThat(CastHistory.countCastBy(gd.pastTurns.lastTurn(), player1Id)).isEqualTo(2);
            assertThat(CastHistory.countCastBy(gd.pastTurns.lastTurn(), player2Id)).isEqualTo(1);
            assertThat(CastHistory.countCast(gd.turnHistory()) == 0).isTrue();
        }

        @Test
        @DisplayName("This turn's draws are last turn's once the next turn begins")
        void snapshotsCardsDrawnLastTurn() {
            LibraryHistoryFixtures.drew(gd, player1Id, 2);
            LibraryHistoryFixtures.drew(gd, player2Id, 1);
            LastTurnFixtures.cardsDrawn(gd, player1Id, 99);

            turnProgressionService.advanceTurn(gd);

            assertThat(LibraryHistory.cardsDrawn(gd.pastTurns.lastTurn(), player1Id)).isEqualTo(2);
            assertThat(LibraryHistory.cardsDrawn(gd.pastTurns.lastTurn(), player2Id)).isEqualTo(1);
            assertThat(gd.turnHistory().events(LibraryEvent.Drew.class)).isEmpty();
        }

        @Test
        @DisplayName("Phases added to one turn don't carry over to the next")
        void resetsAdditionalCombatPairs() {
            PhaseFixtures.addCombatMainPhasePairs(gd, 2);

            turnProgressionService.advanceTurn(gd);

            assertThat(PhaseFixtures.addedCombatMainPhasePairs(gd)).isEqualTo(0);
        }

        @Test
        @DisplayName("Resets cleanupDiscardPending to false")
        void resetsCleanupDiscardPending() {
            gd.turnRecords.cleanupDiscardPending = true;

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.turnRecords.cleanupDiscardPending).isFalse();
        }

        @Test
        @DisplayName("Drains mana pools at the turn boundary and again as the untap step ends")
        void drainsManaPoolsAtTurnBoundary() {
            turnProgressionService.advanceTurn(gd);

            // CR 500.5: mana empties as each step ends; no player gets priority in the untap step (CR 502.4),
            // so the game goes straight on to the upkeep.
            verify(turnCleanupService, org.mockito.Mockito.times(2)).drainManaPools(gd);
            assertThat(gd.currentStep).isEqualTo(TurnStep.UPKEEP);
        }

        @Test
        @DisplayName("Untaps permanents for the new active player")
        void untapsPermanents() {
            gd.activePlayerId = player1Id;

            turnProgressionService.advanceTurn(gd);

            // New active player is player2
            verify(untapStepService).untapPermanents(gd, player2Id);
        }

        @Test
        @DisplayName("A queued skipped untap step is consumed and skips the whole step")
        void skipsQueuedUntapStep() {
            gd.activePlayerId = player1Id;
            FloatingCombatRules.skipNext(gd, player2Id, SkipKind.UNTAP_STEP, 1);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.activePlayerId).isEqualTo(player2Id);
            assertThat(FloatingCombatRules.skipNextCount(gd, player2Id, SkipKind.UNTAP_STEP)).isZero();
            verify(untapStepService).untapPermanents(gd, player2Id, null, true);
        }

        @Test
        @DisplayName("Only one queued untap-step skip is consumed per turn")
        void consumesOneQueuedUntapStepSkipAtATime() {
            gd.activePlayerId = player1Id;
            FloatingCombatRules.skipNext(gd, player2Id, SkipKind.UNTAP_STEP, 2);

            turnProgressionService.advanceTurn(gd);

            assertThat(FloatingCombatRules.skipNextCount(gd, player2Id, SkipKind.UNTAP_STEP)).isEqualTo(1);
        }

        @Test
        @DisplayName("Keeps this turn's entries as last turn's and starts the new turn with none")
        void clearsPermanentsEnteredThisTurn() {
            Card entered = newNamedCard();
            enteredEarlierThisTurn(gd, player1Id, entered);

            turnProgressionService.advanceTurn(gd);

            assertThat(EntryHistory.cardsEnteredByController(gd.turnHistory()).values().stream().flatMap(List::stream)).isEmpty();
            assertThat(EntryHistory.cardsEnteredUnder(gd.pastTurns.lastTurn(), player1Id)).containsExactly(entered);
        }

        @Test
        @DisplayName("Processes pending may abilities before completing turn advance")
        void processesPermayAbilitiesIfPresent() {
            gd.pendingMayAbilities.add(newMayAbility());

            turnProgressionService.advanceTurn(gd);

            verify(playerInputService).processNextMayAbility(gd);
            // completeTurnAdvance should NOT be called — awaiting may ability
            verify(gameLogService, never()).append(eq(gd), argThat((GameLogEntry logEntry) -> logEntry.plainText().contains("Turn")));
        }
    }

    // =========================================================================
    // advanceTurn — Mindslaver turn control
    // =========================================================================

    @Nested
    @DisplayName("advanceTurn — Mindslaver turn control")
    class MindslaverTurnControl {

        /** A control effect the duration clock began as the controlled player's turn began. */
        private void controlBegunWithTurn(UUID controllerId, UUID controlledId, boolean extraTurnAfter) {
            gd.putFloatingEffect(com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect.onPlayer(
                    "Mindslaver", null, controllerId,
                    new com.github.laxika.magicalvibes.model.effect.ControlPlayerEffect(controllerId, extraTurnAfter),
                    controlledId,
                    com.github.laxika.magicalvibes.model.effect.Duration.DURING_AFFECTED_PLAYERS_NEXT_TURN));
        }

        @Test
        @DisplayName("Activates Mindslaver control when pending turn control exists")
        void activatesMindslaver() {
            gd.activePlayerId = player1Id;
            controlBegunWithTurn(player1Id, player2Id, false);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.mindControlledPlayerId()).isEqualTo(player2Id);
            assertThat(gd.mindControllerPlayerId()).isEqualTo(player1Id);
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Player1 controls Player2 this turn (Mindslaver).")));
        }

        @Test
        @DisplayName("Does not activate Mindslaver when controller is no longer in the game")
        void doesNotActivateWhenControllerNotInGame() {
            gd.activePlayerId = player1Id;
            UUID unknownPlayer = UUID.randomUUID();
            controlBegunWithTurn(unknownPlayer, player2Id, false);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.mindControlledPlayerId()).isNull();
            assertThat(gd.mindControllerPlayerId()).isNull();
        }

        @Test
        @DisplayName("Emrakul flag schedules an extra turn when control activates")
        void schedulesExtraTurnWhenControlActivates() {
            gd.activePlayerId = player1Id;
            controlBegunWithTurn(player1Id, player2Id, true);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.mindControlledPlayerId()).isEqualTo(player2Id);
            assertThat(extraTurnPlayers(gd)).containsExactly(player2Id);
            assertThat(gd.extraTurns.getFirst().skipsUntapStep()).isFalse();
            assertThat(WaitingEffects.turnControlExtraTurns(gd)).isEmpty();
        }

        @Test
        @DisplayName("Does not schedule extra turn when control fails to activate")
        void doesNotScheduleExtraTurnWhenControllerGone() {
            gd.activePlayerId = player1Id;
            UUID unknownPlayer = UUID.randomUUID();
            controlBegunWithTurn(unknownPlayer, player2Id, true);

            turnProgressionService.advanceTurn(gd);

            assertThat(gd.mindControlledPlayerId()).isNull();
            assertThat(gd.extraTurns).isEmpty();
            assertThat(WaitingEffects.turnControlExtraTurns(gd)).isEmpty();
        }
    }

    // =========================================================================
    // completeTurnAdvance
    // =========================================================================

    @Nested
    @DisplayName("completeTurnAdvance")
    class CompleteTurnAdvance {

        @Test
        @DisplayName("Logs turn start message")
        void logsTurnStart() {
            gd.activePlayerId = player1Id;
            gd.turnNumber = 3;

            turnProgressionService.completeTurnAdvance(gd);

            verify(gameLogService).append(eq(gd), eq(GameLog.text("Turn 3 begins. Player1's turn.")));
        }

        @Test
        @DisplayName("Broadcasts game state after turn advance")
        void broadcastsGameState() {
            gd.activePlayerId = player1Id;
            gd.turnNumber = 1;

            turnProgressionService.completeTurnAdvance(gd);

            verifyStateInvalidated();
        }
    }

    // =========================================================================
    // handleCombatResult
    // =========================================================================

    @Nested
    @DisplayName("handleCombatResult")
    class HandleCombatResult {

        @Test
        @DisplayName("DONE does not advance or auto-pass")
        void doneDoesNothing() {
            gd.currentStep = TurnStep.DECLARE_BLOCKERS;

            turnProgressionService.handleCombatResult(CombatResult.DONE, gd);

            // Step should not change
            assertThat(gd.currentStep).isEqualTo(TurnStep.DECLARE_BLOCKERS);
            verify(autoPassService, never()).resolveAutoPass(any(), any(), any());
            verify(autoPassService, never()).resolveAutoPassCombatTriggers(any());
        }

        @Test
        @DisplayName("AUTO_PASS_ONLY resolves auto pass but does not advance step")
        void autoPassOnlyResolvesAutoPass() {
            gd.currentStep = TurnStep.DECLARE_BLOCKERS;

            turnProgressionService.handleCombatResult(CombatResult.AUTO_PASS_ONLY, gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.DECLARE_BLOCKERS);
            verify(autoPassService).resolveAutoPass(eq(gd), any(), isNull());
        }

        @Test
        @DisplayName("AUTO_PASS_RESOLVE_COMBAT_TRIGGERS resolves combat triggers and auto pass")
        void autoPassResolveCombatTriggers() {
            gd.currentStep = TurnStep.COMBAT_DAMAGE;

            turnProgressionService.handleCombatResult(CombatResult.AUTO_PASS_RESOLVE_COMBAT_TRIGGERS, gd);

            verify(autoPassService).resolveAutoPassCombatTriggers(gd);
            verify(autoPassService).resolveAutoPass(eq(gd), any(), isNull());
        }
    }

    // =========================================================================
    // resolveAutoPass
    // =========================================================================

    @Nested
    @DisplayName("resolveAutoPass")
    class ResolveAutoPass {

        @Test
        @DisplayName("Processes pending may abilities before auto-passing when stack is empty")
        void processesMayAbilitiesBeforeAutoPass() {
            gd.pendingMayAbilities.add(newMayAbility());

            turnProgressionService.resolveAutoPass(gd);

            verify(playerInputService).processNextMayAbility(gd);
            verify(autoPassService, never()).resolveAutoPass(any(), any(), any());
        }

        @Test
        @DisplayName("Deals combat damage that waited for a choice before any player may get priority")
        void finishesParkedCombatDamageFirst() {
            gd.currentStep = TurnStep.COMBAT_DAMAGE;
            gd.combatRecords.waitingDamage = parkedCombatDamage(0);
            when(combatService.resolveCombatDamage(gd)).thenAnswer(call -> {
                verify(autoPassService, never()).resolveAutoPass(any(), any(), any());
                gd.combatRecords.waitingDamage = null;
                return CombatResult.AUTO_PASS_ONLY;
            });

            turnProgressionService.resolveAutoPass(gd);

            verify(combatService).resolveCombatDamage(gd);
            verify(autoPassService).resolveAutoPass(eq(gd), any(), isNull());
        }

        @Test
        @DisplayName("Leaves combat damage waiting while one of its choices is unanswered")
        void leavesParkedCombatDamageWaitingForItsChoices() {
            gd.currentStep = TurnStep.COMBAT_DAMAGE;
            gd.combatRecords.waitingDamage = parkedCombatDamage(1);

            turnProgressionService.resolveAutoPass(gd);

            verify(combatService, never()).resolveCombatDamage(any());
        }

        private CombatDamageState parkedCombatDamage(int unansweredChoices) {
            CombatDamageState state = new CombatDamageState(CombatDamageState.Phase.REGULAR);
            state.awaitingOptionalDamageChoices = true;
            state.pendingOptionalDamageChoices = unansweredChoices;
            return state;
        }

        @Test
        @DisplayName("Does not process may abilities when stack is non-empty")
        void doesNotProcessMayAbilitiesWithStack() {
            gd.pendingMayAbilities.add(newMayAbility());
            gd.stack.add(new StackEntry(
                    StackEntryType.INSTANT_SPELL,
                    new Card(), player1Id, "Test", List.of(), 0));

            turnProgressionService.resolveAutoPass(gd);

            verify(playerInputService, never()).processNextMayAbility(any());
            verify(autoPassService).resolveAutoPass(eq(gd), any(), isNull());
        }

        @Test
        @DisplayName("Does not process may abilities when awaiting input")
        void doesNotProcessMayAbilitiesWhenAwaitingInput() {
            gd.pendingMayAbilities.add(newMayAbility());
            gd.interaction.beginInteraction(new PendingInteraction.PermanentChoice(null, java.util.List.of(), java.util.List.of(), null, "Choose a permanent."));

            turnProgressionService.resolveAutoPass(gd);

            verify(playerInputService, never()).processNextMayAbility(any());
            verify(autoPassService).resolveAutoPass(eq(gd), any(), isNull());
        }

        @Test
        @DisplayName("Delegates to autoPassService when no may abilities pending")
        void delegatesToAutoPassService() {
            turnProgressionService.resolveAutoPass(gd);

            verify(autoPassService).resolveAutoPass(eq(gd), any(), isNull());
        }
    }

    // =========================================================================
    // Delegation methods
    // =========================================================================

    @Nested
    @DisplayName("Delegation methods")
    class DelegationMethods {

        @Test
        @DisplayName("applyCleanupResets delegates to turnCleanupService")
        void applyCleanupResetsDelegates() {
            turnProgressionService.applyCleanupResets(gd);

            verify(turnCleanupService).applyCleanupResets(gd);
        }

    }

    // =========================================================================
    // advanceTurn — turn boundary from CLEANUP
    // =========================================================================

    @Nested
    @DisplayName("advanceStep — advances turn from CLEANUP")
    class AdvanceTurnFromCleanup {

        @Test
        @DisplayName("Advances to a new turn when stepping past CLEANUP (next is null)")
        void advancesToNewTurnFromCleanup() {
            gd.currentStep = TurnStep.CLEANUP;
            gd.activePlayerId = player1Id;

            turnProgressionService.advanceStep(gd);

            // advanceTurn should have been called, switching active player; no player gets priority in
            // the untap step (CR 502.4), so the new turn goes on to its upkeep.
            assertThat(gd.activePlayerId).isEqualTo(player2Id);
            verify(untapStepService).untapPermanents(gd, player2Id);
            assertThat(gd.currentStep).isEqualTo(TurnStep.UPKEEP);
            assertThat(gd.turnNumber).isEqualTo(2);
        }
    }

    private void verifyStateInvalidated() {
        verify(mutationCoordinator).emit(
                eq(gd), any(GameEventFact.StateInvalidated.class),
                eq(GameEventAudience.allPlayers()));
    }
}
