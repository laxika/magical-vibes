package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.event.GameEventAudience;
import com.github.laxika.magicalvibes.model.event.GameEventBatch;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.event.GameEventKind;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.input.choice.ManaChoiceSupport;
import org.springframework.test.util.ReflectionTestUtils;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import com.github.laxika.magicalvibes.service.event.GameEventDispatcher;
import com.github.laxika.magicalvibes.service.event.GameEventSubscriber;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.interaction.MayAbilityChoiceInteractionHandler;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class InputCompletionServiceTest {

    @Test
    void doesNotResumeEffectsOrPriorityWhileASubgameIsPending() {
        gameData.waitingForSubgame = true;
        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));
        verifyNoInteractions(playerInputService, turnProgressionService, effectResolutionService);
    }

    @Test
    void queuedManaChoiceIsPresentedBeforePriorityResumes() {
        InteractionHandlerRegistry registry = mock(InteractionHandlerRegistry.class);
        ReflectionTestUtils.setField(service, "interactionHandlerRegistry", registry);
        var choice = new PendingInteraction.ColorChoice(playerId, null, null,
                com.github.laxika.magicalvibes.model.ChoiceContext.ManaColorChoice.builder()
                        .playerId(playerId).amount(1).fixedColorOptions(List.of(com.github.laxika.magicalvibes.model.ManaColor.BLUE)).build(),
                List.of("BLUE"), "Choose a color of mana");
        gameData.pendingInteractions.add(choice);

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        verify(registry).begin(gameData, choice);
        assertThat(gameData.pendingInteractions).isEmpty();
        verifyNoInteractions(playerInputService, turnProgressionService, effectResolutionService);
    }

    @Test
    void answeredNestedPromptReturnsToItsOuterPromptWithoutResumingAnything() {
        InteractionHandlerRegistry registry = new InteractionHandlerRegistry(() -> coordinator);
        ReflectionTestUtils.setField(service, "interactionHandlerRegistry", registry);
        var outer = new PendingInteraction.ColorChoice(playerId, null, null,
                com.github.laxika.magicalvibes.model.ChoiceContext.ManaColorChoice.builder()
                        .playerId(playerId).amount(1).fixedColorOptions(List.of(com.github.laxika.magicalvibes.model.ManaColor.BLUE)).build(),
                List.of("BLUE"), "Outer prompt");
        gameData.interaction.beginInteraction(outer);
        UUID outerDecision = gameData.interaction.activeDecisionId();
        gameData.interaction.openNestedPromptWindow();
        gameData.interaction.beginInteraction(new PendingInteraction.ColorChoice(playerId, null, null,
                com.github.laxika.magicalvibes.model.ChoiceContext.ManaColorChoice.builder()
                        .playerId(playerId).amount(1).fixedColorOptions(List.of(com.github.laxika.magicalvibes.model.ManaColor.RED)).build(),
                List.of("RED"), "Nested prompt"));
        gameData.interaction.closeNestedPromptWindow();
        gameData.interaction.clearAwaitingInput();
        parkResolution();

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        assertThat(gameData.interaction.activeInteraction()).isSameAs(outer);
        assertThat(gameData.interaction.activeDecisionId()).isEqualTo(outerDecision);
        assertThat(gameData.interaction.hasSuspendedInteraction()).isFalse();
        assertThat(gameData.pendingEffectResolutionEntry).isNotNull();
        assertThat(lastKinds()).containsExactly(GameEventKind.DECISION_REQUESTED, GameEventKind.STATE_INVALIDATED);
        verifyNoInteractions(playerInputService, turnProgressionService, effectResolutionService,
                stateBasedActionService);
    }

    @Test
    void pendingRegenerationChoiceIsServicedBeforePriorityResumes() {
        var choice = new PendingInteraction.ColorChoice(playerId, UUID.randomUUID(), null,
                new com.github.laxika.magicalvibes.model.ChoiceContext.RegenerationShieldChoice(
                        UUID.randomUUID(), java.util.Map.of("Plain shield", "PLAIN")),
                List.of("Plain shield"), "Choose a shield");
        gameData.pendingInteractions.add(choice);
        doAnswer(invocation -> {
            gameData.interaction.beginInteraction(choice);
            return null;
        }).when(stateBasedActionService).performStateBasedActions(gameData);

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        assertThat(gameData.interaction.activeInteraction()).isSameAs(choice);
        verifyNoInteractions(playerInputService, turnProgressionService, effectResolutionService);
    }

    @Test
    @DisplayName("An entry batch member's as-enters choice is asked before may abilities, the parked resolution and priority")
    void entryBatchAsEntersChoiceComesBeforeTheRestOfTheEpilogue() {
        var batch = mock(com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport.class);
        ReflectionTestUtils.setField(service, "battlefieldEntryBatchSupport", batch);
        org.mockito.Mockito.when(batch.continueAsEntersChoices(gameData)).thenReturn(true);

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        verify(batch).continueAsEntersChoices(gameData);
        verifyNoInteractions(playerInputService, turnProgressionService, effectResolutionService);
    }

    @Test
    void resumesPendingDrawsBeforeTriggerChoicesAndPriority() {
        DrawService drawService = mock(DrawService.class);
        ReflectionTestUtils.setField(service, "drawService", drawService);
        gameData.pendingCardDraws.add(new com.github.laxika.magicalvibes.model.PendingCardDraw.OneDraw(
                com.github.laxika.magicalvibes.model.replacement.DrawEvent.of(playerId, java.util.Set.of())));
        doAnswer(invocation -> {
            gameData.pendingCardDraws.clear();
            return null;
        }).when(drawService).resumePendingCardDraws(gameData);

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        InOrder order = inOrder(drawService, playerInputService, turnProgressionService);
        order.verify(drawService).resumePendingCardDraws(gameData);
        order.verify(playerInputService).processNextMayAbility(gameData);
        order.verify(turnProgressionService).resolveAutoPass(gameData);
    }

    @Test
    @DisplayName("Draws a replacement's effects interrupted are drawn once those effects finish, before the outer resolution resumes")
    void drawsResumeBetweenAFinishedDrawReplacementAndItsOuterResolution() {
        DrawService drawService = mock(DrawService.class);
        ReflectionTestUtils.setField(service, "drawService", drawService);
        StackEntry outer = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), playerId, "Divination",
                new java.util.ArrayList<>());
        StackEntry replacement = new StackEntry(StackEntryType.ACTIVATED_ABILITY, new Card(), playerId,
                "Words of Wind's draw replacement", new java.util.ArrayList<>());
        replacement.setDrawReplacement(true);
        gameData.pendingEffectResolutionEntry = replacement;
        gameData.pendingCardDraws.add(new com.github.laxika.magicalvibes.model.PendingCardDraw.OneDraw(
                com.github.laxika.magicalvibes.model.replacement.DrawEvent.of(playerId, java.util.Set.of())));
        List<String> happened = new java.util.ArrayList<>();
        doAnswer(invocation -> {
            if (!DrawService.drawReplacementResolutionPending(gameData)) {
                happened.add("draw");
                gameData.pendingCardDraws.clear();
            }
            return null;
        }).when(drawService).resumePendingCardDraws(gameData);
        doAnswer(invocation -> {
            StackEntry resumed = invocation.getArgument(1);
            happened.add(resumed.getDescription());
            gameData.pendingEffectResolutionEntry = resumed == replacement ? outer : null;
            return null;
        }).when(effectResolutionService).resolveEffectsFrom(eq(gameData), any(StackEntry.class), anyInt());

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        assertThat(happened).containsExactly("Words of Wind's draw replacement", "draw", "Divination");
    }

    @Test
    @DisplayName("Cards waiting to be ordered for a library's bottom are ordered before the resolution goes on, whatever is on the stack")
    void queuedBottomOrderDoesNotWaitForAnEmptyStack() {
        var warpWorldService = mock(com.github.laxika.magicalvibes.service.WarpWorldService.class);
        ReflectionTestUtils.setField(service, "warpWorldService", warpWorldService);
        gameData.stack.add(new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), playerId, "Divination",
                new java.util.ArrayList<>()));
        gameData.pendingLibraryBottomReorders.add(new com.github.laxika.magicalvibes.model.LibraryBottomReorderRequest(
                playerId, List.of(new Card(), new Card())));
        doAnswer(invocation -> {
            gameData.interaction.beginInteraction(new PendingInteraction.LibraryReorder(playerId,
                    gameData.pendingLibraryBottomReorders.pollFirst().cards(), true, playerId, "Order"));
            return null;
        }).when(warpWorldService).beginNextPendingLibraryBottomReorder(gameData);

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        verify(warpWorldService).beginNextPendingLibraryBottomReorder(gameData);
        verifyNoInteractions(playerInputService, turnProgressionService, effectResolutionService);
    }

    @Mock private PlayerInputService playerInputService;
    @Mock private TurnProgressionService turnProgressionService;
    @Mock private StateBasedActionService stateBasedActionService;
    @Mock private EffectResolutionService effectResolutionService;

    private InputCompletionService service;
    private GameLogService gameLogService;
    private GameMutationCoordinator coordinator;
    private RecordingSubscriber events;
    private GameData gameData;
    private UUID playerId;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test-game", playerId, "Alice");
        gameData.status = GameStatus.RUNNING;

        events = new RecordingSubscriber();
        coordinator = new GameMutationCoordinator(new GameEventDispatcher(List.of(events)));
        gameLogService = new GameLogService(coordinator);
        service = new InputCompletionService(
                playerInputService,
                coordinator,
                turnProgressionService,
                stateBasedActionService,
                effectResolutionService);
    }

    @Test
    void noFurtherInputPublishesOneStateObservationAfterAutoPass() {
        gameData.priorityPassedBy.add(playerId);
        doAnswer(invocation -> {
            assertThat(gameData.priorityPassedBy).isEmpty();
            return null;
        }).when(turnProgressionService).resolveAutoPass(gameData);

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        assertThat(lastKinds()).containsExactly(GameEventKind.STATE_INVALIDATED);
        InOrder order = inOrder(playerInputService, turnProgressionService);
        order.verify(playerInputService).processNextMayAbility(gameData);
        order.verify(turnProgressionService).resolveAutoPass(gameData);
    }

    @Test
    void inputLogJoinsTheOuterAnswerBatchBeforeTheStableStateObservation() {
        doAnswer(invocation -> {
            assertThat(gameData.gameLog)
                    .extracting(entry -> entry.plainText())
                    .containsExactly("Alice chooses red.");
            return null;
        }).when(turnProgressionService).resolveAutoPass(gameData);

        mutate(() -> {
            gameLogService.append(gameData, GameLog.text("Alice chooses red."));
            service.processMayAbilitiesThenAutoPass(gameData);
        });

        assertThat(events.batches).singleElement().satisfies(batch -> {
            assertThat(batch.events())
                    .extracting(event -> event.fact().kind())
                    .containsExactly(
                            GameEventKind.GAME_LOG_APPENDED,
                            GameEventKind.STATE_INVALIDATED);
            assertThat(batch.events().getFirst().fact())
                    .isEqualTo(new GameEventFact.GameLogAppended(0));
            assertThat(batch.events())
                    .allSatisfy(event -> assertThat(event.audience())
                            .isEqualTo(GameEventAudience.allPlayers()));
        });
    }

    @Test
    void preservingPriorityVariantPublishesAfterAutoPassWithoutClearingPasses() {
        gameData.priorityPassedBy.add(playerId);
        doAnswer(invocation -> {
            assertThat(gameData.priorityPassedBy).containsExactly(playerId);
            return null;
        }).when(turnProgressionService).resolveAutoPass(gameData);

        mutate(() -> service.processMayAbilitiesThenAutoPassPreservingPriority(gameData));

        assertThat(lastKinds()).containsExactly(GameEventKind.STATE_INVALIDATED);
        assertThat(gameData.priorityPassedBy).containsExactly(playerId);
    }

    @Test
    void pendingMayAbilityPublishesItsDecisionAndDoesNotPublishStateOrAutoPass() {
        gameData.pendingMayAbilities.add(pendingMayAbility());
        InteractionHandlerRegistry interactions = mayInteractionRegistry();
        doAnswer(invocation -> {
            PendingMayAbility pending = gameData.pendingMayAbilities.getFirst();
            interactions.begin(gameData, new PendingInteraction.MayAbilityChoice(
                    pending.controllerId(), pending.description(), pending.manaCost()));
            return null;
        }).when(playerInputService).processNextMayAbility(gameData);

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        assertThat(lastKinds()).containsExactly(GameEventKind.DECISION_REQUESTED);
        assertThat(gameData.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        verifyNoInteractions(turnProgressionService, effectResolutionService);
    }

    @Test
    void parkedResolutionResumesBeforeAutoPassAndPublishesOnlyAfterItIsDrained() {
        StackEntry parked = parkResolution();
        doAnswer(invocation -> {
            gameData.pendingEffectResolutionEntry = null;
            gameData.pendingEffectResolutionIndex = 0;
            return null;
        }).when(effectResolutionService).resolveEffectsFrom(gameData, parked, 2);
        doAnswer(invocation -> {
            assertThat(gameData.pendingEffectResolutionEntry).isNull();
            return null;
        }).when(turnProgressionService).resolveAutoPass(gameData);

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        assertThat(lastKinds()).containsExactly(GameEventKind.STATE_INVALIDATED);
        InOrder order = inOrder(effectResolutionService, turnProgressionService);
        order.verify(effectResolutionService).resolveEffectsFrom(gameData, parked, 2);
        order.verify(turnProgressionService).resolveAutoPass(gameData);
    }

    @Test
    void interactionOpenedByParkedResolutionRemainsTheOnlyObservation() {
        StackEntry parked = parkResolution();
        InteractionHandlerRegistry interactions = mayInteractionRegistry();
        doAnswer(invocation -> {
            gameData.pendingEffectResolutionEntry = null;
            interactions.begin(gameData, new PendingInteraction.MayAbilityChoice(
                    playerId, GameText.plain("Choose the next mode"), null));
            return null;
        }).when(effectResolutionService).resolveEffectsFrom(gameData, parked, 2);

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        assertThat(lastKinds()).containsExactly(GameEventKind.DECISION_REQUESTED);
        verify(turnProgressionService, never()).resolveAutoPass(gameData);
    }

    @Test
    void chainedInputKeepsDecisionAsBarrierBeforePostAnswerState() {
        InteractionHandlerRegistry interactions = mayInteractionRegistry();

        mutate(() -> {
            interactions.begin(gameData, new PendingInteraction.MayAbilityChoice(
                    playerId, GameText.plain("Choose again"), null));
            service.publishStateAfterInput(gameData);
        });

        assertThat(lastKinds()).containsExactly(
                GameEventKind.DECISION_REQUESTED,
                GameEventKind.STATE_INVALIDATED);
    }

    @Test
    void queuedInteractionDoesNotCoalesceAwayThePrePromptStateObservation() {
        InteractionHandlerRegistry interactions = mayInteractionRegistry();

        mutate(() -> {
            service.publishStateAfterInput(gameData);
            interactions.begin(gameData, new PendingInteraction.MayAbilityChoice(
                    playerId, GameText.plain("Choose again"), null));
        });

        assertThat(lastKinds()).containsExactly(
                GameEventKind.STATE_INVALIDATED,
                GameEventKind.DECISION_REQUESTED);
    }

    @Test
    void autoPassAndCompletionInvalidationsCoalesceWithinOneAnswer() {
        doAnswer(invocation -> {
            coordinator.invalidateAllPlayerViews(gameData);
            return null;
        }).when(turnProgressionService).resolveAutoPass(gameData);

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        assertThat(lastKinds()).containsExactly(GameEventKind.STATE_INVALIDATED);
    }

    @Test
    void gameEndDuringAutoPassPublishesGameEndWithoutAStateInvalidation() {
        doAnswer(invocation -> {
            gameData.status = GameStatus.FINISHED;
            coordinator.emit(
                    gameData,
                    new GameEventFact.GameEnded(GameEventFact.GameResult.DRAW, null),
                    GameEventAudience.allPlayers());
            return null;
        }).when(turnProgressionService).resolveAutoPass(gameData);

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        assertThat(lastKinds()).containsExactly(GameEventKind.GAME_ENDED);
    }

    @Test
    void stateBasedActionsRunBeforeTheStableCompletionObservation() {
        doAnswer(invocation -> {
            gameData.playerLifeTotals.put(playerId, 7);
            return null;
        }).when(stateBasedActionService).performStateBasedActions(gameData);
        doAnswer(invocation -> {
            assertThat(gameData.playerLifeTotals.get(playerId)).isEqualTo(7);
            return null;
        }).when(turnProgressionService).resolveAutoPass(gameData);

        mutate(() -> service.sbaProcessMayAbilitiesThenAutoPass(gameData));

        assertThat(lastKinds()).containsExactly(GameEventKind.STATE_INVALIDATED);
        InOrder order = inOrder(stateBasedActionService, turnProgressionService);
        order.verify(stateBasedActionService).performStateBasedActions(gameData);
        order.verify(turnProgressionService).resolveAutoPass(gameData);
    }

    @Test
    @DisplayName("An interaction opened by state-based actions defers pending may abilities and auto-pass")
    void interactionOpenedByStateBasedActionsDefersMayAbilities() {
        gameData.pendingMayAbilities.add(pendingMayAbility());
        InteractionHandlerRegistry interactions = mayInteractionRegistry();
        doAnswer(invocation -> {
            interactions.begin(gameData, new PendingInteraction.MayAbilityChoice(
                    playerId, GameText.plain("Choose a legendary permanent to keep"), null));
            return null;
        }).when(stateBasedActionService).performStateBasedActions(gameData);

        mutate(() -> service.sbaProcessMayAbilitiesThenAutoPassPreservingPriority(gameData));

        assertThat(lastKinds()).containsExactly(GameEventKind.DECISION_REQUESTED);
        assertThat(gameData.pendingMayAbilities).hasSize(1);
        verify(playerInputService, never()).processNextMayAbility(gameData);
        verify(turnProgressionService, never()).resolveAutoPass(gameData);
    }

    @Test
    @DisplayName("State-based actions are not checked while an effect resolution is parked")
    void stateBasedActionsAreNotCheckedWhileAResolutionIsParked() {
        parkResolution();
        gameData.pendingMayAbilities.add(pendingMayAbility());

        mutate(() -> service.sbaProcessMayAbilitiesThenAutoPassPreservingPriority(gameData));

        verify(stateBasedActionService, never()).performStateBasedActions(gameData);
        verify(playerInputService).processNextMayAbility(gameData);
    }

    @Test
    void manaAbilityCompletionPublishesAfterSbaAndAutoPassWithoutResumingAnUnrelatedPark() {
        StackEntry parked = parkResolution();
        doAnswer(invocation -> {
            assertThat(gameData.pendingEffectResolutionEntry).isSameAs(parked);
            return null;
        }).when(turnProgressionService).resolveAutoPass(gameData);

        mutate(() -> service.sbaThenAutoPassWithoutResumingParkedResolution(gameData));

        assertThat(lastKinds()).containsExactly(GameEventKind.STATE_INVALIDATED);
        assertThat(gameData.pendingEffectResolutionEntry).isSameAs(parked);
        InOrder order = inOrder(stateBasedActionService, turnProgressionService);
        order.verify(stateBasedActionService).performStateBasedActions(gameData);
        order.verify(turnProgressionService).resolveAutoPass(gameData);
        verifyNoInteractions(effectResolutionService);
    }

    @Test
    @DisplayName("An answered mana ability parked mid-steps finishes before the payment prompt it was activated under returns")
    void parkedManaAbilityFinishesBeforeTheOuterPromptReturns() {
        InteractionHandlerRegistry registry = new InteractionHandlerRegistry(() -> coordinator);
        ReflectionTestUtils.setField(service, "interactionHandlerRegistry", registry);
        var outer = new PendingInteraction.MayAbilityChoice(playerId, GameText.plain("Pay {1}?"), null);
        gameData.interaction.beginInteraction(outer);
        gameData.interaction.openNestedPromptWindow();
        gameData.interaction.beginInteraction(new PendingInteraction.MayAbilityChoice(
                playerId, GameText.plain("Nested prompt"), null));
        gameData.interaction.closeNestedPromptWindow();
        gameData.interaction.clearAwaitingInput();
        ManaChoiceSupport manaChoiceSupport = mock(ManaChoiceSupport.class);
        ReflectionTestUtils.setField(service, "manaChoiceSupport", manaChoiceSupport);
        StackEntry manaAbility = parkResolution();
        manaAbility.setManaAbility(true);
        doAnswer(invocation -> {
            assertThat(gameData.interaction.activeInteraction()).isNull();
            gameData.pendingEffectResolutionEntry = null;
            return null;
        }).when(effectResolutionService).resolveEffectsFrom(gameData, manaAbility, 2);

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        verify(effectResolutionService).resolveEffectsFrom(gameData, manaAbility, 2);
        verify(manaChoiceSupport).finishManaAbilityResolvedInSteps(gameData, manaAbility);
        assertThat(gameData.interaction.activeInteraction()).isSameAs(outer);
        verifyNoInteractions(playerInputService, turnProgressionService, stateBasedActionService);
    }

    @Test
    @DisplayName("A parked mana ability that asks another question stops the epilogue with that question active")
    void parkedManaAbilityAskingAgainStopsTheEpilogue() {
        StackEntry manaAbility = parkResolution();
        manaAbility.setManaAbility(true);
        InteractionHandlerRegistry interactions = mayInteractionRegistry();
        var next = new PendingInteraction.MayAbilityChoice(playerId, GameText.plain("Next step"), null);
        doAnswer(invocation -> {
            interactions.begin(gameData, next);
            return null;
        }).when(effectResolutionService).resolveEffectsFrom(gameData, manaAbility, 2);

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        assertThat(gameData.interaction.activeInteraction()).isSameAs(next);
        verifyNoInteractions(playerInputService, turnProgressionService, stateBasedActionService);
    }

    @Test
    @DisplayName("A parked mana ability waiting on a you-may it made itself has that asked before the payment prompt it was activated under returns")
    void parkedManaAbilitysOwnMayAbilityIsAskedBeforeTheOuterPromptReturns() {
        var outer = new PendingInteraction.MayAbilityChoice(playerId, GameText.plain("Pay {1}?"), null);
        gameData.interaction.beginInteraction(outer);
        gameData.interaction.openNestedPromptWindow();
        gameData.interaction.beginInteraction(new PendingInteraction.MayAbilityChoice(
                playerId, GameText.plain("Nested prompt"), null));
        gameData.interaction.closeNestedPromptWindow();
        gameData.interaction.clearAwaitingInput();
        StackEntry manaAbility = parkResolution();
        manaAbility.setManaAbility(true);
        manaAbility.setMayAbilitiesWaitingBefore(1);
        gameData.pendingMayAbilities.add(pendingMayAbility());
        gameData.pendingMayAbilities.addFirst(pendingMayAbility());

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        verify(playerInputService).processNextMayAbility(gameData);
        verify(effectResolutionService, never()).resolveEffectsFrom(any(), any(), anyInt());
        assertThat(gameData.interaction.activeInteraction()).isNotSameAs(outer);
        assertThat(gameData.interaction.hasSuspendedInteraction()).isTrue();
        verifyNoInteractions(turnProgressionService, stateBasedActionService);
    }

    @Test
    @DisplayName("A parked mana ability waiting on a you-may it made itself is not resumed before that is asked")
    void parkedManaAbilityWaitsForItsOwnMayAbility() {
        StackEntry manaAbility = parkResolution();
        manaAbility.setManaAbility(true);
        gameData.pendingMayAbilities.add(pendingMayAbility());

        mutate(() -> service.processMayAbilitiesThenAutoPass(gameData));

        verify(effectResolutionService, never()).resolveEffectsFrom(any(), any(), anyInt());
        verify(playerInputService).processNextMayAbility(gameData);
    }

    @Test
    void validationExceptionDiscardsAnIncompleteAnswersObservation() {
        assertThatThrownBy(() -> mutate(() -> {
            service.publishStateAfterInput(gameData);
            throw new IllegalStateException("invalid answer");
        }))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("invalid answer");

        assertThat(events.batches).isEmpty();
    }

    @Test
    void alreadyFinishedGameDoesNothing() {
        gameData.status = GameStatus.FINISHED;

        service.processMayAbilitiesThenAutoPass(gameData);

        verifyNoInteractions(
                playerInputService,
                turnProgressionService,
                stateBasedActionService,
                effectResolutionService);
        assertThat(events.batches).isEmpty();
    }

    private InteractionHandlerRegistry mayInteractionRegistry() {
        InteractionHandlerRegistry registry = new InteractionHandlerRegistry(() -> coordinator);
        registry.register(new MayAbilityChoiceInteractionHandler(mock(MayAbilityHandlerService.class)));
        return registry;
    }

    private StackEntry parkResolution() {
        Card card = namedCard("Paused ability");
        StackEntry entry = TestStackDoor.triggered(card, playerId, card.getName(), List.of());
        gameData.pendingEffectResolutionEntry = entry;
        gameData.pendingEffectResolutionIndex = 2;
        return entry;
    }

    private PendingMayAbility pendingMayAbility() {
        Card card = namedCard("Optional ability");
        return new PendingMayAbility(card, playerId, List.of(), GameText.plain("Use optional ability?"));
    }

    private static Card namedCard(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(com.github.laxika.magicalvibes.service.input.choice.Epilogue.class)
    @DisplayName("Ending a choice runs exactly the epilogue its continuation named")
    void endRunsTheNamedEpilogue(com.github.laxika.magicalvibes.service.input.choice.Epilogue epilogue) {
        InputCompletionService ending = spy(service);
        lenient().doNothing().when(ending).processMayAbilitiesThenAutoPass(gameData);
        lenient().doNothing().when(ending).processMayAbilitiesThenAutoPassPreservingPriority(gameData);
        lenient().doNothing().when(ending).sbaProcessMayAbilitiesThenAutoPass(gameData);
        lenient().doNothing().when(ending).sbaProcessMayAbilitiesThenAutoPassPreservingPriority(gameData);
        lenient().doNothing().when(ending).publishStateAfterInput(gameData);
        lenient().doNothing().when(ending).sbaThenAutoPassWithoutResumingParkedResolution(gameData);
        lenient().doNothing().when(ending).completeDeathReplayOrSba(gameData);
        lenient().doNothing().when(ending).continueStartGameAfterChoice(gameData);

        ending.end(gameData, epilogue);

        verify(ending).end(gameData, epilogue);
        switch (epilogue) {
            case MAY_THEN_AUTO_PASS -> verify(ending).processMayAbilitiesThenAutoPass(gameData);
            case MAY_THEN_AUTO_PASS_KEEPING_PASSES ->
                    verify(ending).processMayAbilitiesThenAutoPassPreservingPriority(gameData);
            case SBA_MAY_THEN_AUTO_PASS -> verify(ending).sbaProcessMayAbilitiesThenAutoPass(gameData);
            case SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES ->
                    verify(ending).sbaProcessMayAbilitiesThenAutoPassPreservingPriority(gameData);
            case PUBLISH_STATE -> verify(ending).publishStateAfterInput(gameData);
            case WITHOUT_RESUMING_PARKED -> verify(ending).sbaThenAutoPassWithoutResumingParkedResolution(gameData);
            case DEATH_REPLAY_OR_SBA -> verify(ending).completeDeathReplayOrSba(gameData);
            case START_GAME -> verify(ending).continueStartGameAfterChoice(gameData);
            case NONE -> {
            }
        }
        verifyNoMoreInteractions(ending);
    }

    @Test
    @DisplayName("A direct resume resolves the parked entry from its index at once, then ends with the named epilogue")
    void resumeThenEndsWithTheNamedEpilogue() {
        StackEntry parked = parkResolution();
        InputCompletionService ending = spy(service);
        doNothing().when(ending).sbaProcessMayAbilitiesThenAutoPass(gameData);

        ending.resumeParkedResolutionThen(gameData, com.github.laxika.magicalvibes.service.input.choice.Epilogue
                .SBA_MAY_THEN_AUTO_PASS);

        InOrder order = inOrder(effectResolutionService, ending);
        order.verify(effectResolutionService).resolveEffectsFrom(gameData, parked, 2);
        order.verify(ending).sbaProcessMayAbilitiesThenAutoPass(gameData);
    }

    @Test
    @DisplayName("A direct resume whose resumed effects open a prompt stops there without the epilogue")
    void resumeThatAsksSkipsTheEpilogue() {
        StackEntry parked = parkResolution();
        doAnswer(invocation -> {
            gameData.interaction.beginInteraction(new PendingInteraction.ColorChoice(playerId, null, null, null,
                    List.of("A"), "Next"));
            return null;
        }).when(effectResolutionService).resolveEffectsFrom(gameData, parked, 2);
        InputCompletionService ending = spy(service);

        ending.resumeParkedResolutionThen(gameData, com.github.laxika.magicalvibes.service.input.choice.Epilogue
                .MAY_THEN_AUTO_PASS_KEEPING_PASSES);

        verify(ending, never()).end(any(), any());
        verify(ending, never()).processMayAbilitiesThenAutoPassPreservingPriority(any());
    }

    @Test
    @DisplayName("A direct resume with nothing parked only ends, and with no epilogue named only resumes")
    void resumeWithNothingParkedOnlyEnds() {
        InputCompletionService ending = spy(service);
        doNothing().when(ending).processMayAbilitiesThenAutoPass(gameData);

        ending.resumeParkedResolutionThen(gameData, com.github.laxika.magicalvibes.service.input.choice.Epilogue
                .MAY_THEN_AUTO_PASS);
        StackEntry parked = parkResolution();
        ending.resumeParkedResolutionThen(gameData, com.github.laxika.magicalvibes.service.input.choice.Epilogue.NONE);

        verify(ending).processMayAbilitiesThenAutoPass(gameData);
        verify(effectResolutionService).resolveEffectsFrom(gameData, parked, 2);
        verifyNoMoreInteractions(effectResolutionService);
    }

    @Test
    @DisplayName("A direct resume that asks a queued \"you may\" asks it at once instead of ending")
    void resumeAsksAQueuedMayInsteadOfEnding() {
        StackEntry parked = parkResolution();
        doAnswer(invocation -> {
            gameData.pendingMayAbilities.add(pendingMayAbility());
            return null;
        }).when(effectResolutionService).resolveEffectsFrom(gameData, parked, 2);
        InputCompletionService ending = spy(service);

        ending.resumeParkedResolutionThenAskQueuedMay(gameData,
                com.github.laxika.magicalvibes.service.input.choice.Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES);

        verify(playerInputService).processNextMayAbility(gameData);
        verify(ending, never()).end(any(), any());
    }

    @Test
    @DisplayName("A direct resume that asks a queued \"you may\" ends with the epilogue when none is queued, and with nothing when a prompt opened")
    void resumeAskingQueuedMayEndsOrStops() {
        StackEntry parked = parkResolution();
        InputCompletionService ending = spy(service);
        doNothing().when(ending).processMayAbilitiesThenAutoPassPreservingPriority(gameData);

        ending.resumeParkedResolutionThenAskQueuedMay(gameData,
                com.github.laxika.magicalvibes.service.input.choice.Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        gameData.pendingMayAbilities.add(pendingMayAbility());
        gameData.interaction.beginInteraction(new PendingInteraction.ColorChoice(playerId, null, null, null,
                List.of("A"), "Open"));
        ending.resumeParkedResolutionThenAskQueuedMay(gameData,
                com.github.laxika.magicalvibes.service.input.choice.Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES);

        verify(effectResolutionService, org.mockito.Mockito.times(2)).resolveEffectsFrom(gameData, parked, 2);
        verify(ending).processMayAbilitiesThenAutoPassPreservingPriority(gameData);
        verifyNoInteractions(playerInputService);
    }

    @Test
    @DisplayName("A death replacement answer completes the stopped choice again when nothing else is asked first")
    void deathReplayOrSbaReplaysTheStoppedChoice() {
        var removal = mock(com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService.class);
        var permanentChoices = mock(PermanentChoiceHandlerService.class);
        ReflectionTestUtils.setField(service, "permanentRemovalService", removal);
        ReflectionTestUtils.setField(service, "permanentChoiceHandlerService", permanentChoices);
        InputCompletionService ending = spy(service);
        gameData.pendingDeathReplacementChoiceReplay = new GameData.MayPaymentReplay(null, null);

        ending.completeDeathReplayOrSba(gameData);

        verify(permanentChoices).completeChoiceAgainAfterDeathReplacements(gameData);
        verify(ending, never()).sbaProcessMayAbilitiesThenAutoPass(gameData);
    }

    @Test
    @DisplayName("A death replacement answer checks state-based actions when no replay is due or another question comes first")
    void deathReplayOrSbaFallsBackToStateBasedActions() {
        var removal = mock(com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService.class);
        var permanentChoices = mock(PermanentChoiceHandlerService.class);
        ReflectionTestUtils.setField(service, "permanentRemovalService", removal);
        ReflectionTestUtils.setField(service, "permanentChoiceHandlerService", permanentChoices);
        InputCompletionService ending = spy(service);
        doNothing().when(ending).sbaProcessMayAbilitiesThenAutoPass(gameData);

        ending.completeDeathReplayOrSba(gameData);
        gameData.pendingDeathReplacementChoiceReplay = new GameData.MayPaymentReplay(null, null);
        org.mockito.Mockito.when(removal.awaitsDeathReplacementChoiceBeforeRerun(gameData)).thenReturn(true);
        ending.completeDeathReplayOrSba(gameData);

        verify(ending, org.mockito.Mockito.times(2)).sbaProcessMayAbilitiesThenAutoPass(gameData);
        verifyNoInteractions(permanentChoices);
    }

    @Test
    @DisplayName("A pregame answer asks the next pregame \"you may\" and goes on starting the game when nothing is left")
    void startGameContinuesStartingTheGameWhenNothingIsPending() {
        var mulligans = mock(com.github.laxika.magicalvibes.service.MulliganService.class);
        ReflectionTestUtils.setField(service, "mulliganService", mulligans);

        service.continueStartGameAfterChoice(gameData);

        verify(playerInputService).processNextMayAbility(gameData);
        verify(mulligans).continueStartGame(gameData);
    }

    @Test
    @DisplayName("A pregame answer waits to start the game while another pregame \"you may\" is asked")
    void startGameWaitsWhileAnotherPregameChoiceIsAsked() {
        var mulligans = mock(com.github.laxika.magicalvibes.service.MulliganService.class);
        ReflectionTestUtils.setField(service, "mulliganService", mulligans);
        gameData.pendingMayAbilities.add(new com.github.laxika.magicalvibes.model.PendingMayAbility(
                namedCard("Pregame"), playerId, List.of(),
                com.github.laxika.magicalvibes.model.text.GameText.plain("Reveal it?")));

        service.continueStartGameAfterChoice(gameData);

        verify(playerInputService).processNextMayAbility(gameData);
        verifyNoInteractions(mulligans);
    }

    private void mutate(Runnable operation) {
        coordinator.mutate(gameData, operation);
    }

    private List<GameEventKind> lastKinds() {
        return events.batches.getLast().events().stream()
                .map(event -> event.fact().kind())
                .toList();
    }

    private static final class RecordingSubscriber implements GameEventSubscriber {
        private final List<GameEventBatch> batches = new ArrayList<>();

        @Override
        public void onGameEvents(GameEventBatch batch) {
            batches.add(batch);
        }
    }
}
