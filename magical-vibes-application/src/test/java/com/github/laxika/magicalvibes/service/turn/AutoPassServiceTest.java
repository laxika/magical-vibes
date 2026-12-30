package com.github.laxika.magicalvibes.service.turn;

import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.cast.ActiveStaticEffectStubs;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.event.GameEventAudience;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.StackResolutionService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AutoPassServiceTest {

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private GameActionAvailabilityService actionAvailabilityService;

    @Mock
    private com.github.laxika.magicalvibes.service.trigger.TriggerBatchService triggerBatchService;

    @Mock
    private StackResolutionService stackResolutionService;

    @Mock
    private CombatAttackService combatAttackService;

    @Mock
    private PotentialManaService potentialManaService;

    @Mock
    private GameMutationCoordinator mutationCoordinator;

    @Mock
    private StateBasedActionService stateBasedActionService;

    @Mock
    private com.github.laxika.magicalvibes.service.planar.PlanechaseService planechaseService;

    @Mock
    private com.github.laxika.magicalvibes.service.trigger.StackedModalTriggerService stackedModalTriggerService;

    @Mock
    private com.github.laxika.magicalvibes.service.trigger.StackedDividedDamageTriggerService stackedDividedDamageTriggerService;

    @InjectMocks
    private AutoPassService sut;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        ActiveStaticEffectStubs.stub(gameQueryService, org.mockito.Mockito.mock(ConditionEvaluationService.class));
        org.springframework.test.util.ReflectionTestUtils.setField(sut, "planechaseService", planechaseService);
        lenient().when(gameQueryService.withQueryScope(any(GameData.class), any()))
                .thenAnswer(invocation -> ((java.util.function.Supplier<?>)
                        invocation.getArgument(1)).get());

        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.status = GameStatus.RUNNING;
        gd.activePlayerId = player1Id;
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        gd.playerBattlefields.put(player1Id, new ArrayList<>());
        gd.playerBattlefields.put(player2Id, new ArrayList<>());
    }

    @Test
    void preservesPriorityWhenAPlanarRollCanBePaid() {
        gd.planechase = new com.github.laxika.magicalvibes.model.planar.PlanechaseState();
        when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
        when(planechaseService.canOfferRoll(gd, player1Id)).thenReturn(true);
        sut.resolveAutoPass(gd, ignored -> { throw new AssertionError("Turn advanced past a legal roll"); }, null);
        assertThat(gd.priorityPassedBy).isEmpty();
        verify(planechaseService).canOfferRoll(gd, player1Id);
    }

    @Test
    void preservesPriorityWhenADelayedTriggerPaymentCanBeMade() {
        gd.activePlayerId = player2Id;
        when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
        when(actionAvailabilityService.getAvailableDelayedTriggerPayments(gd, player1Id)).thenReturn(List.of(
                new GameActionAvailabilityService.DelayedTriggerPayment(null, new Card(), player1Id, "{2}")));
        sut.resolveAutoPass(gd, ignored -> { throw new AssertionError("Turn advanced past a payable obligation"); }, null);
        assertThat(gd.priorityPassedBy).isEmpty();
        verify(actionAvailabilityService).getAvailableDelayedTriggerPayments(gd, player1Id);
    }

    @Nested
    @DisplayName("resolveAutoPass")
    class ResolveAutoPass {

        @Test
        @DisplayName("Returns immediately when game is not running")
        void returnsImmediatelyWhenGameNotRunning() {
            gd.status = GameStatus.FINISHED;
            TurnStep stepBefore = gd.currentStep;

            sut.resolveAutoPass(gd, ignored -> {}, null);

            assertThat(gd.currentStep).isEqualTo(stepBefore);
            verify(stateBasedActionService, never()).performStateBasedActions(gd);
            verify(mutationCoordinator, never()).emit(any(), any(), any());
        }

        @Test
        void checksForLossesAfterLeavingUntapBeforeOfferingPriority() {
            gd.currentStep = TurnStep.UNTAP;
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(null);
            org.mockito.Mockito.doAnswer(invocation -> {
                if (gd.currentStep == TurnStep.UPKEEP) gd.status = GameStatus.FINISHED;
                return null;
            }).when(stateBasedActionService).performStateBasedActions(gd);

            sut.resolveAutoPass(gd, game -> game.currentStep = TurnStep.UPKEEP, null);

            assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
            verify(stateBasedActionService, times(2)).performStateBasedActions(gd);
            verifyNoInteractions(actionAvailabilityService);
        }

        @Test
        @DisplayName("Runs state-based actions before handing off priority")
        void runsStateBasedActionsBeforeHandingOffPriority() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            sut.resolveAutoPass(gd, ignored -> {}, null);

            verify(stateBasedActionService).performStateBasedActions(gd);
            verifyStateInvalidated();
        }

        @Test
        @DisplayName("Stops auto-pass when state-based actions finish the game")
        void stopsWhenStateBasedActionsFinishGame() {
            org.mockito.Mockito.doAnswer(invocation -> {
                gd.status = GameStatus.FINISHED;
                return null;
            }).when(stateBasedActionService).performStateBasedActions(gd);

            sut.resolveAutoPass(gd, ignored -> {}, null);

            verify(stateBasedActionService).performStateBasedActions(gd);
            verifyNoInteractions(actionAvailabilityService);
            verify(mutationCoordinator, never()).emit(any(), any(), any());
        }

        @Test
        @DisplayName("Doesn't pass for the player who keeps priority, though they have nothing to play")
        void stopsForThePlayerWhoKeepsPriority() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);

            sut.resolveAutoPass(gd, ignored -> { throw new AssertionError("Step advanced"); }, player1Id);

            assertThat(gd.priorityPassedBy).isEmpty();
            verifyStateInvalidated();
        }

        @Test
        @DisplayName("Passes for another player and then stops for the one who keeps priority")
        void passesForOthersBeforeThePlayerWhoKeepsPriority() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player2Id, player1Id);

            sut.resolveAutoPass(gd, ignored -> { throw new AssertionError("Step advanced"); }, player1Id);

            assertThat(gd.priorityPassedBy).containsExactly(player2Id);
        }

        @Test
        @DisplayName("Stops when stack is non-empty")
        void stopsWhenStackIsNonEmpty() {
            gd.stack.add(TestStackDoor.triggered(new Card(),
                    player1Id,
                    "Test trigger",
                    List.of()
            ));

            sut.resolveAutoPass(gd, ignored -> {}, null);

            assertThat(gd.currentStep).isEqualTo(TurnStep.PRECOMBAT_MAIN);
            verifyStateInvalidated();
        }

        @Test
        @DisplayName("No player gets priority in a cleanup step in which nothing happened, not even with a stop there (CR 514.3)")
        void passesThroughAnOrdinaryCleanupStep() {
            gd.currentStep = TurnStep.CLEANUP;
            gd.playerAutoStopSteps.put(player1Id, java.util.Set.of(TurnStep.CLEANUP));
            org.mockito.Mockito.lenient().when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);

            sut.resolveAutoPass(gd, game -> game.status = GameStatus.FINISHED, null);

            assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
            verifyNoInteractions(actionAvailabilityService);
        }

        @Test
        @DisplayName("A player with a stop gets priority in a cleanup step in which something happened (CR 514.3a)")
        void stopsInACleanupStepThatGivesPriority() {
            gd.currentStep = TurnStep.CLEANUP;
            gd.turnRecords.cleanupStepGivesPriority = true;
            gd.playerAutoStopSteps.put(player1Id, java.util.Set.of(TurnStep.CLEANUP));
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);

            sut.resolveAutoPass(gd, ignored -> { throw new AssertionError("Advanced past the cleanup step"); }, null);

            assertThat(gd.currentStep).isEqualTo(TurnStep.CLEANUP);
            verifyStateInvalidated();
        }

        @Test
        @DisplayName("Stops when AI priority holder has playable cards")
        void stopsWhenAiPriorityHolderHasPlayableCards() {
            gd.aiPlayerIds.add(player1Id);
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            sut.resolveAutoPass(gd, ignored -> {}, null);

            assertThat(gd.currentStep).isEqualTo(TurnStep.PRECOMBAT_MAIN);
            verifyStateInvalidated();
            verify(gameQueryService).withQueryScope(eq(gd), any());
        }

        @Test
        @DisplayName("Stops an AI whose only play is a cast from another zone its untapped lands could pay")
        void stopsAiThatCouldCastFromAnotherZone() {
            gd.aiPlayerIds.add(player1Id);
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(actionAvailabilityService.hasPotentialCast(gd, player1Id)).thenReturn(true);

            sut.resolveAutoPass(gd, ignored -> { throw new AssertionError("Passed over the AI's cast"); }, null);

            assertThat(gd.priorityPassedBy).isEmpty();
            verifyStateInvalidated();
        }

        @Test
        @DisplayName("A simulated game never counts mana the player's lands could add")
        void simulationJudgesTheManaPoolAlone() {
            gd.simulation = true;
            gd.aiPlayerIds.add(player1Id);
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id, player2Id, (UUID) null);

            sut.resolveAutoPass(gd, ignored -> gd.status = GameStatus.FINISHED, null);

            verify(actionAvailabilityService, never()).hasPotentialCast(any(), any());
        }

        @Test
        @DisplayName("Auto-passes human priority holder with playable cards at a non-stop step")
        void autoPassesHumanWithPlayableCardsAtNonStopStep() {
            // Human (not in aiPlayerIds) holds a castable instant (e.g. Mutagenic Growth) but the
            // current step is not in their auto-stop set — they should be auto-passed, not stopped.
            gd.currentStep = TurnStep.UPKEEP;
            gd.playerAutoStopSteps.put(player1Id,
                    java.util.Set.of(TurnStep.PRECOMBAT_MAIN, TurnStep.POSTCOMBAT_MAIN));
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id, player2Id, (UUID) null);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));
            when(actionAvailabilityService.getPlayableCardIndices(gd, player2Id)).thenReturn(List.of());

            boolean[] advanceCalled = {false};
            sut.resolveAutoPass(gd, ignored -> {
                advanceCalled[0] = true;
                ignored.status = GameStatus.FINISHED;
            }, null);

            assertThat(advanceCalled[0]).isTrue();
            assertThat(gd.priorityPassedBy).contains(player1Id);
        }

        @Test
        @DisplayName("Stops human priority holder with playable cards at a configured stop step")
        void stopsHumanWithPlayableCardsAtConfiguredStopStep() {
            gd.currentStep = TurnStep.PRECOMBAT_MAIN;
            gd.playerAutoStopSteps.put(player1Id, java.util.Set.of(TurnStep.PRECOMBAT_MAIN));
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            sut.resolveAutoPass(gd, ignored -> {}, null);

            assertThat(gd.currentStep).isEqualTo(TurnStep.PRECOMBAT_MAIN);
            assertThat(gd.priorityPassedBy).doesNotContain(player1Id);
            verifyStateInvalidated();
        }

        @Test
        @DisplayName("Auto-passes when priority holder has no playable cards")
        void autoPassesWhenNothingToPlay() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id, player2Id, (UUID) null);
            when(actionAvailabilityService.getPlayableCardIndices(any(), any())).thenReturn(List.of());

            boolean[] advanceCalled = {false};
            sut.resolveAutoPass(gd, ignored -> {
                advanceCalled[0] = true;
                // Simulate step advancement ending the loop by finishing the game
                ignored.status = GameStatus.FINISHED;
            }, null);

            assertThat(advanceCalled[0]).isTrue();
        }

        @Test
        @DisplayName("Advances step when both players have passed priority")
        void advancesStepWhenBothPassed() {
            // First call: no priority holder (both already passed) → advance
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(null);

            boolean[] advanceCalled = {false};
            sut.resolveAutoPass(gd, ignored -> {
                advanceCalled[0] = true;
                ignored.status = GameStatus.FINISHED;
            }, null);

            assertThat(advanceCalled[0]).isTrue();
        }

        @Test
        @DisplayName("Stops at declare blockers for attacking player when blockers exist")
        void stopsAtDeclareBlockersWhenBlockersExist() {
            gd.currentStep = TurnStep.DECLARE_BLOCKERS;
            gd.activePlayerId = player1Id;

            Permanent blocker = createPermanent();
            blocker.setBlocking(true);
            gd.playerBattlefields.get(player2Id).add(blocker);

            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of());
            when(gameQueryService.getOpponentId(gd, player1Id)).thenReturn(player2Id);

            sut.resolveAutoPass(gd, ignored -> {}, null);

            verifyStateInvalidated();
        }

        @Test
        @DisplayName("Stops at auto-stop steps configured for the priority holder")
        void stopsAtAutoStopSteps() {
            gd.playerAutoStopSteps.put(player1Id, java.util.Set.of(TurnStep.PRECOMBAT_MAIN));

            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of());

            sut.resolveAutoPass(gd, ignored -> {}, null);

            verifyStateInvalidated();
        }

        @Test
        @DisplayName("Waiting triggers go on the stack after state-based actions and before anyone gets priority")
        void putsWaitingTriggersOnTheStackFirst() {
            when(triggerBatchService.putWaitingTriggers(gd)).thenReturn(true);

            sut.resolveAutoPass(gd, ignored -> { throw new AssertionError("Turn advanced past a trigger's choice"); }, null);

            org.mockito.InOrder order = org.mockito.Mockito.inOrder(stateBasedActionService, triggerBatchService);
            order.verify(stateBasedActionService).performStateBasedActions(gd);
            order.verify(triggerBatchService).putWaitingTriggers(gd);
            verifyNoInteractions(actionAvailabilityService);
            verifyStateInvalidated();
        }

        @Test
        @DisplayName("What triggers as a step begins goes on the stack before anyone gets priority in it")
        void putsStepTriggersOnTheStackAfterAdvancing() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(null);
            when(triggerBatchService.putWaitingTriggers(gd)).thenReturn(false, true);

            sut.resolveAutoPass(gd, game -> game.currentStep = TurnStep.BEGINNING_OF_COMBAT, null);

            assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);
            verify(triggerBatchService, times(2)).putWaitingTriggers(gd);
        }

        @Test
        @DisplayName("Returns when awaiting input inside loop")
        void returnsWhenAwaitingInput() {
            gd.interaction.beginInteraction(new PendingInteraction.PermanentChoice(null, java.util.List.of(), java.util.List.of(), null, "Choose a permanent."));

            sut.resolveAutoPass(gd, ignored -> {}, null);

            verify(stateBasedActionService, never()).performStateBasedActions(gd);
            verifyStateInvalidated();
        }

        @Test
        @DisplayName("Stops at declare attackers when opponent forces attack and creatures available")
        void stopsAtDeclareAttackersWhenForcedToAttack() {
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;
            gd.activePlayerId = player1Id;

            // Player1 has an untapped creature that can attack
            Permanent creature = createPermanent();
            creature.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(creature);

            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of());
            when(combatAttackService.isOpponentForcedToAttack(gd, player1Id)).thenReturn(true);
            when(combatAttackService.getAttackableCreatureIndices(gd, player1Id)).thenReturn(List.of(0));

            sut.resolveAutoPass(gd, ignored -> {}, null);

            // Should stop — active player must declare attackers
            verifyStateInvalidated();
            assertThat(gd.priorityPassedBy).doesNotContain(player1Id);
        }

        @Test
        @DisplayName("Auto-passes declare attackers when not forced to attack")
        void autoPassesDeclareAttackersWhenNotForced() {
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;
            gd.activePlayerId = player1Id;

            Permanent creature = createPermanent();
            creature.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(creature);

            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id, player2Id);
            when(actionAvailabilityService.getPlayableCardIndices(any(), any())).thenReturn(List.of());
            when(combatAttackService.isOpponentForcedToAttack(gd, player1Id)).thenReturn(false);

            boolean[] advanceCalled = {false};
            sut.resolveAutoPass(gd, ignored -> {
                advanceCalled[0] = true;
                ignored.status = GameStatus.FINISHED;
            }, null);

            assertThat(advanceCalled[0]).isTrue();
        }

        @Test
        @DisplayName("Auto-passes declare attackers when forced but attackers already declared")
        void autoPassesDeclareAttackersWhenForcedButAttackersDeclared() {
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;
            gd.activePlayerId = player1Id;

            // Player1 has a creature that is already attacking
            Permanent creature = createPermanent();
            creature.setSummoningSick(false);
            creature.setAttacking(true);
            gd.playerBattlefields.get(player1Id).add(creature);

            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id, player2Id);
            when(actionAvailabilityService.getPlayableCardIndices(any(), any())).thenReturn(List.of());

            boolean[] advanceCalled = {false};
            sut.resolveAutoPass(gd, ignored -> {
                advanceCalled[0] = true;
                ignored.status = GameStatus.FINISHED;
            }, null);

            // Should auto-pass because attackers are already declared
            assertThat(advanceCalled[0]).isTrue();
        }

        @Test
        @DisplayName("Auto-passes declare attackers when forced but no attackable creatures")
        void autoPassesDeclareAttackersWhenForcedButNoAttackableCreatures() {
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;
            gd.activePlayerId = player1Id;

            // No creatures on battlefield
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id, player2Id);
            when(actionAvailabilityService.getPlayableCardIndices(any(), any())).thenReturn(List.of());
            when(combatAttackService.isOpponentForcedToAttack(gd, player1Id)).thenReturn(true);
            when(combatAttackService.getAttackableCreatureIndices(gd, player1Id)).thenReturn(List.of());

            boolean[] advanceCalled = {false};
            sut.resolveAutoPass(gd, ignored -> {
                advanceCalled[0] = true;
                ignored.status = GameStatus.FINISHED;
            }, null);

            // Should auto-pass because no creatures can attack (CR 508.1d)
            assertThat(advanceCalled[0]).isTrue();
        }

        @Test
        @DisplayName("Flushes pending mana-ability triggers to stack (CR 603.3)")
        void flushesPendingManaAbilityTriggers() {
            StackEntry pendingTrigger = TestStackDoor.triggered(new Card(), player2Id, "Viridian Revel trigger", List.of());
            gd.pendingManaAbilityTriggers.add(pendingTrigger);
            gd.priorityPassedBy.add(player1Id);

            // After flush, stack is non-empty so auto-pass stops
            sut.resolveAutoPass(gd, ignored -> {}, null);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getDescription()).isEqualTo("Viridian Revel trigger");
            assertThat(gd.pendingManaAbilityTriggers).isEmpty();
            // Priority should be cleared so both players get a chance to respond
            assertThat(gd.priorityPassedBy).isEmpty();
            verifyStateInvalidated();
        }

        @Test
        @DisplayName("No-op when no pending mana-ability triggers")
        void noOpWhenNoPendingManaAbilityTriggers() {
            assertThat(gd.pendingManaAbilityTriggers).isEmpty();
            // Game finishes immediately so loop exits
            gd.status = GameStatus.FINISHED;

            sut.resolveAutoPass(gd, ignored -> {}, null);

            assertThat(gd.pendingManaAbilityTriggers).isEmpty();
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Broadcasts once when second player has playable cards after first auto-passes")
        void broadcastsAfterSingleAutoPass() {
            // First call: player1 has priority, nothing to play → auto-pass
            // Second call: player2 (AI) has priority, has playable cards → stop
            gd.aiPlayerIds.add(player2Id);
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id, player2Id);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of());
            when(actionAvailabilityService.getPlayableCardIndices(gd, player2Id)).thenReturn(List.of(0));

            sut.resolveAutoPass(gd, ignored -> {}, null);

            // Player1 auto-passed, player2 was not auto-passed (has playable cards)
            assertThat(gd.priorityPassedBy).containsExactly(player1Id);
            // Single broadcast when player2 can act (no intermediate broadcast after player1's auto-pass)
            verify(mutationCoordinator, times(1)).emit(
                    eq(gd), any(GameEventFact.StateInvalidated.class),
                    eq(GameEventAudience.allPlayers()));
        }
    }

    @Nested
    @DisplayName("hasInstantSpeedActivatedAbility")
    class HasInstantSpeedActivatedAbility {

        @Test
        @DisplayName("Returns false when battlefield is empty")
        void returnsFalseWhenBattlefieldEmpty() {
            assertThat(sut.hasInstantSpeedActivatedAbility(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("Returns false for card with no abilities")
        void returnsFalseForVanillaCreature() {
            Card card = new Card();
            Permanent perm = new Permanent(card);
            gd.playerBattlefields.get(player1Id).add(perm);

            assertThat(sut.hasInstantSpeedActivatedAbility(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("Returns false for sorcery-speed activated ability")
        void returnsFalseForSorcerySpeedAbility() {
            Card card = createCardWithAbility(
                    new ActivatedAbility(true, "{1}", List.of(DealDamageEffect.toAnyTarget(1)),
                            "Test ability", ActivationTimingRestriction.SORCERY_SPEED));
            gd.playerBattlefields.get(player1Id).add(new Permanent(card));

            assertThat(sut.hasInstantSpeedActivatedAbility(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("Returns false for upkeep-only activated ability")
        void returnsFalseForUpkeepOnlyAbility() {
            Card card = createCardWithAbility(
                    new ActivatedAbility(true, "{6}", List.of(DealDamageEffect.toAnyTarget(1)),
                            "Untap", ActivationTimingRestriction.ONLY_DURING_YOUR_UPKEEP));
            gd.playerBattlefields.get(player1Id).add(new Permanent(card));

            assertThat(sut.hasInstantSpeedActivatedAbility(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("Returns false for mana ability")
        void returnsFalseForManaAbility() {
            Card card = createCardWithAbility(
                    new ActivatedAbility(true, null, List.of(new AwardAnyColorManaEffect()),
                            "Add one mana of any color"));
            gd.playerBattlefields.get(player1Id).add(new Permanent(card));

            assertThat(sut.hasInstantSpeedActivatedAbility(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("Returns false for loyalty ability")
        void returnsFalseForLoyaltyAbility() {
            Card card = createCardWithAbility(
                    new ActivatedAbility(1, List.of(DealDamageEffect.toAnyTarget(3)), "Deal 3 damage"));
            gd.playerBattlefields.get(player1Id).add(new Permanent(card));

            assertThat(sut.hasInstantSpeedActivatedAbility(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("Returns false when tapped permanent has tap ability")
        void returnsFalseWhenTappedWithTapAbility() {
            Card card = createCardWithAbility(
                    new ActivatedAbility(true, "{1}", List.of(DealDamageEffect.toAnyTarget(1)),
                            "Deal 1 damage"));
            Permanent perm = new Permanent(card);
            perm.tap();
            gd.playerBattlefields.get(player1Id).add(perm);

            assertThat(sut.hasInstantSpeedActivatedAbility(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("Returns true for untapped permanent with instant-speed tap ability")
        void returnsTrueForInstantSpeedAbility() {
            Card card = createCardWithAbility(
                    new ActivatedAbility(true, "{1}", List.of(DealDamageEffect.toAnyTarget(1)),
                            "Deal 1 damage"));
            gd.playerBattlefields.get(player1Id).add(new Permanent(card));

            assertThat(sut.hasInstantSpeedActivatedAbility(gd, player1Id)).isTrue();
        }

        @Test
        @DisplayName("Returns true for no-tap instant-speed ability")
        void returnsTrueForNoTapAbility() {
            Card card = createCardWithAbility(
                    new ActivatedAbility(false, "{1}", List.of(DealDamageEffect.toAnyTarget(1)),
                            "Deal 1 damage"));
            gd.playerBattlefields.get(player1Id).add(new Permanent(card));

            assertThat(sut.hasInstantSpeedActivatedAbility(gd, player1Id)).isTrue();
        }

        @Test
        @DisplayName("Does not consider opponent's permanents")
        void doesNotConsiderOpponentPermanents() {
            Card card = createCardWithAbility(
                    new ActivatedAbility(true, "{1}", List.of(DealDamageEffect.toAnyTarget(1)),
                            "Deal 1 damage"));
            gd.playerBattlefields.get(player2Id).add(new Permanent(card));

            assertThat(sut.hasInstantSpeedActivatedAbility(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("Returns false for attack-only ability when not attacking")
        void returnsFalseForAttackOnlyWhenNotAttacking() {
            Card card = createCardWithAbility(
                    new ActivatedAbility(false, "{1}", List.of(DealDamageEffect.toAnyTarget(1)),
                            "Attack ability", ActivationTimingRestriction.ONLY_WHILE_ATTACKING));
            gd.playerBattlefields.get(player1Id).add(new Permanent(card));

            assertThat(sut.hasInstantSpeedActivatedAbility(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("Returns true for attack-only ability when permanent is attacking")
        void returnsTrueForAttackOnlyWhenAttacking() {
            Card card = createCardWithAbility(
                    new ActivatedAbility(false, "{1}", List.of(DealDamageEffect.toAnyTarget(1)),
                            "Attack ability", ActivationTimingRestriction.ONLY_WHILE_ATTACKING));
            Permanent perm = new Permanent(card);
            perm.setAttacking(true);
            gd.playerBattlefields.get(player1Id).add(perm);

            assertThat(sut.hasInstantSpeedActivatedAbility(gd, player1Id)).isTrue();
        }
    }

    @Nested
    @DisplayName("resolveAutoPassCombatTriggers")
    class ResolveAutoPassCombatTriggers {

        @Test
        @DisplayName("Returns immediately when stack is empty")
        void returnsImmediatelyWhenStackEmpty() {
            gd.stack.clear();

            sut.resolveAutoPassCombatTriggers(gd);

            assertThat(gd.stack).isEmpty();
            verify(stackResolutionService, never()).resolveTopOfStack(any());
        }

        @Test
        @DisplayName("Returns immediately when game is finished")
        void returnsImmediatelyWhenGameFinished() {
            gd.status = GameStatus.FINISHED;
            gd.stack.add(TestStackDoor.triggered(new Card(),
                    player1Id,
                    "Test trigger",
                    List.of()
            ));

            sut.resolveAutoPassCombatTriggers(gd);

            assertThat(gd.stack).hasSize(1);
            verify(stackResolutionService, never()).resolveTopOfStack(any());
        }

        @Test
        @DisplayName("Resolves stack when both players auto-pass")
        void resolvesStackWhenBothAutoPass() {
            gd.stack.add(TestStackDoor.triggered(new Card(),
                    player1Id,
                    "Test trigger",
                    List.of()
            ));

            // Both players pass (null = both passed), then stack resolves and becomes empty
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(null);
            // After resolveTopOfStack, simulate stack becoming empty
            org.mockito.stubbing.Answer<Void> clearStack = invocation -> {
                gd.stack.clear();
                return null;
            };
            org.mockito.Mockito.doAnswer(clearStack).when(stackResolutionService).resolveTopOfStack(gd);

            sut.resolveAutoPassCombatTriggers(gd);

            verify(stackResolutionService).resolveTopOfStack(gd);
        }

        @Test
        @DisplayName("Stops when priority holder has playable cards")
        void stopsWhenPriorityHolderHasPlayableCards() {
            gd.stack.add(TestStackDoor.triggered(new Card(),
                    player1Id,
                    "Test trigger",
                    List.of()
            ));

            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            sut.resolveAutoPassCombatTriggers(gd);

            verifyStateInvalidated();
            verify(stackResolutionService, never()).resolveTopOfStack(any());
        }

        @Test
        @DisplayName("Stops when the priority holder could cast a card with the mana their untapped lands add")
        void stopsWhenPriorityHolderCouldCastWithPotentialMana() {
            gd.stack.add(TestStackDoor.triggered(new Card(), player1Id, "Test trigger", List.of()));
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player2Id);
            when(actionAvailabilityService.hasPotentialCast(gd, player2Id)).thenReturn(true);

            sut.resolveAutoPassCombatTriggers(gd);

            verifyStateInvalidated();
            verify(stackResolutionService, never()).resolveTopOfStack(any());
        }

        @Test
        @DisplayName("Stops when priority holder has instant-speed activated ability")
        void stopsWhenPriorityHolderHasActivatedAbility() {
            gd.stack.add(TestStackDoor.triggered(new Card(),
                    player1Id,
                    "Test trigger",
                    List.of()
            ));

            Card card = createCardWithAbility(
                    new ActivatedAbility(true, "{1}", List.of(DealDamageEffect.toAnyTarget(1)),
                            "Deal 1 damage"));
            gd.playerBattlefields.get(player1Id).add(new Permanent(card));

            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of());

            sut.resolveAutoPassCombatTriggers(gd);

            verifyStateInvalidated();
            verify(stackResolutionService, never()).resolveTopOfStack(any());
        }

        @Test
        @DisplayName("Returns when awaiting input")
        void returnsWhenAwaitingInput() {
            gd.stack.add(TestStackDoor.triggered(new Card(),
                    player1Id,
                    "Test trigger",
                    List.of()
            ));
            gd.interaction.beginInteraction(new PendingInteraction.PermanentChoice(null, java.util.List.of(), java.util.List.of(), null, "Choose a permanent."));

            sut.resolveAutoPassCombatTriggers(gd);

            assertThat(gd.stack).hasSize(1);
            verify(stackResolutionService, never()).resolveTopOfStack(any());
        }

        @Test
        @DisplayName("Stops after resolution when pending may abilities exist")
        void stopsAfterResolutionWhenPendingMayAbilities() {
            gd.stack.add(TestStackDoor.triggered(new Card(),
                    player1Id,
                    "Test trigger",
                    List.of()
            ));

            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(null);
            // After resolution, add a pending may ability and keep stack non-empty
            org.mockito.Mockito.doAnswer(inv -> {
                gd.pendingMayAbilities.add(
                        new PendingMayAbility(new Card(), player1Id, List.of(), GameText.plain("May draw a card")));
                return null;
            }).when(stackResolutionService).resolveTopOfStack(gd);

            sut.resolveAutoPassCombatTriggers(gd);

            verify(stackResolutionService).resolveTopOfStack(gd);
            assertThat(gd.pendingMayAbilities).hasSize(1);
        }

        @Test
        @DisplayName("Stops after resolution when awaiting input")
        void stopsAfterResolutionWhenAwaitingInput() {
            gd.stack.add(TestStackDoor.triggered(new Card(),
                    player1Id,
                    "Test trigger",
                    List.of()
            ));

            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(null);
            org.mockito.Mockito.doAnswer(inv -> {
                gd.interaction.beginInteraction(new PendingInteraction.PermanentChoice(null, java.util.List.of(), java.util.List.of(), null, "Choose a permanent."));
                return null;
            }).when(stackResolutionService).resolveTopOfStack(gd);

            sut.resolveAutoPassCombatTriggers(gd);

            verify(stackResolutionService).resolveTopOfStack(gd);
            assertThat(gd.interaction.isAwaitingInput()).isTrue();
        }
    }

    // ---- Test helpers ----

    private static Permanent createPermanent() {
        return new Permanent(new Card());
    }

    private static Card createCardWithAbility(ActivatedAbility ability) {
        Card card = new Card();
        card.addActivatedAbility(ability);
        return card;
    }

    private void verifyStateInvalidated() {
        verify(mutationCoordinator).emit(
                eq(gd), any(GameEventFact.StateInvalidated.class),
                eq(GameEventAudience.allPlayers()));
    }
}
