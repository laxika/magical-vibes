package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.ETBTokenTargetService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.turn.StepTriggerService;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TriggerBatchServiceTest {

    @Mock
    private TriggeredAbilityQueueService triggeredAbilityQueueService;
    @Mock
    private ETBTokenTargetService etbTokenTargetService;
    @Mock
    private StepTriggerService stepTriggerService;
    @Mock
    private StackedModalTriggerService stackedModalTriggerService;
    @Mock
    private StackedDividedDamageTriggerService stackedDividedDamageTriggerService;
    @Mock
    private StateBasedActionService stateBasedActionService;
    @Mock
    private PlayerInputService playerInputService;
    @InjectMocks
    private TriggerBatchService service;

    private final UUID active = UUID.randomUUID();
    private final UUID nonactive = UUID.randomUUID();
    private GameData gameData;

    @BeforeEach
    void setUp() {
        gameData = new GameData(UUID.randomUUID(), "test", active, "Alice");
        gameData.orderedPlayerIds.add(active);
        gameData.orderedPlayerIds.add(nonactive);
        gameData.activePlayerId = active;
        gameData.status = GameStatus.RUNNING;
        lenient().when(triggeredAbilityQueueService.beginTriggerOrder(gameData)).thenAnswer(invocation -> {
            for (StackEntry entry : gameData.stack) {
                if (entry.isInTriggerBatch()) {
                    entry.setTriggerOrderChosen(true);
                }
            }
            return false;
        });
    }

    private StackEntry trigger(UUID controllerId) {
        return TestStackDoor.triggered(new Card(), controllerId, "Test trigger", List.of());
    }

    @Test
    @DisplayName("With nothing waiting no batch opens and no state-based action is checked again")
    void nothingWaiting() {
        assertThat(service.putWaitingTriggers(gameData)).isFalse();

        assertThat(gameData.triggerBatchOpen).isFalse();
        verifyNoInteractions(stateBasedActionService, stackedModalTriggerService);
    }

    @Test
    @DisplayName("Nothing goes on the stack while a spell or ability is resolving")
    void nothingDuringAResolution() {
        gameData.stack.add(trigger(active));
        gameData.resolvingEntry = trigger(active);

        assertThat(service.putWaitingTriggers(gameData)).isFalse();

        verifyNoInteractions(triggeredAbilityQueueService);
    }

    @Test
    @DisplayName("Each player makes every choice of theirs in turn order before the abilities are ordered")
    void choicesInTurnOrderBeforeTheOrder() {
        gameData.stack.add(trigger(nonactive));
        List<UUID> asked = new ArrayList<>();
        StackEntry ofActive = trigger(active);
        StackEntry ofNonactive = trigger(nonactive);
        when(stackedModalTriggerService.announceNextMode(any(), any())).thenAnswer(invocation -> {
            java.util.function.Predicate<StackEntry> theirs = invocation.getArgument(1);
            ofActive.setInTriggerBatch(true);
            ofNonactive.setInTriggerBatch(true);
            asked.add(theirs.test(ofActive) ? active : theirs.test(ofNonactive) ? nonactive : null);
            return false;
        });

        assertThat(service.putWaitingTriggers(gameData)).isFalse();

        assertThat(asked).containsExactly(active, nonactive);
        InOrder order = inOrder(stackedModalTriggerService, triggeredAbilityQueueService);
        order.verify(stackedModalTriggerService, org.mockito.Mockito.times(2)).announceNextMode(any(), any());
        order.verify(triggeredAbilityQueueService).beginTriggerOrder(gameData);
    }

    @Test
    @DisplayName("While a player is asked the batch stays open, and what triggers meanwhile isn't of it")
    void batchStaysOpenAcrossAnAnswer() {
        gameData.stack.add(trigger(active));
        when(stackedModalTriggerService.announceNextMode(any(), any())).thenReturn(true);

        assertThat(service.putWaitingTriggers(gameData)).isTrue();

        assertThat(gameData.triggerBatchOpen).isTrue();
        StackEntry later = trigger(active);
        gameData.stack.add(later);
        service.putWaitingTriggers(gameData);

        assertThat(later.isInTriggerBatch()).isFalse();
    }

    @Test
    @DisplayName("What triggers while a batch is put on the stack is the next batch, after state-based actions")
    void nextBatchAfterStateBasedActions() {
        StackEntry first = trigger(active);
        StackEntry second = trigger(active);
        gameData.stack.add(first);
        doAnswer(invocation -> {
            if (!gameData.stack.contains(second)) {
                gameData.stack.add(second);
            }
            first.setTriggerOrderChosen(true);
            if (second.isInTriggerBatch()) {
                second.setTriggerOrderChosen(true);
            }
            return false;
        }).when(triggeredAbilityQueueService).beginTriggerOrder(gameData);

        assertThat(service.putWaitingTriggers(gameData)).isFalse();

        InOrder order = inOrder(triggeredAbilityQueueService, stateBasedActionService);
        order.verify(triggeredAbilityQueueService).beginTriggerOrder(gameData);
        order.verify(stateBasedActionService).performStateBasedActions(gameData);
        order.verify(triggeredAbilityQueueService).beginTriggerOrder(gameData);
        assertThat(second.isTriggerOrderChosen()).isTrue();
        assertThat(gameData.triggerBatchOpen).isFalse();
    }

    @Test
    @DisplayName("What triggered on an ability triggering joins once the others are ordered, before state-based actions")
    void secondPartBeforeStateBasedActions() {
        StackEntry onAbilityTriggering = trigger(active);
        onAbilityTriggering.setTriggeredByAbilityTriggering(true);
        StackEntry other = trigger(nonactive);
        gameData.stack.add(onAbilityTriggering);
        gameData.stack.add(other);
        List<Boolean> joined = new ArrayList<>();
        doAnswer(invocation -> {
            joined.add(onAbilityTriggering.isInTriggerBatch());
            gameData.stack.stream().filter(StackEntry::isInTriggerBatch)
                    .forEach(entry -> entry.setTriggerOrderChosen(true));
            return false;
        }).when(triggeredAbilityQueueService).beginTriggerOrder(gameData);

        assertThat(service.putWaitingTriggers(gameData)).isFalse();

        assertThat(joined).containsExactly(false, true);
        InOrder order = inOrder(triggeredAbilityQueueService, stateBasedActionService);
        order.verify(triggeredAbilityQueueService, org.mockito.Mockito.times(2)).beginTriggerOrder(gameData);
        order.verify(stateBasedActionService).performStateBasedActions(gameData);
    }

    @Test
    @DisplayName("A queued target choice is begun for the first player in turn order who has one")
    void queuedChoiceOfTheActivePlayerFirst() {
        PermanentChoiceContext.ETBSpellTargetTrigger ofNonactive = spellTarget(nonactive);
        PermanentChoiceContext.ETBSpellTargetTrigger ofActive = spellTarget(active);
        gameData.pendingInteractions.add(ofNonactive);
        gameData.pendingInteractions.add(ofActive);
        List<Object> begun = new ArrayList<>();
        doAnswer(invocation -> begun.add(gameData.pendingInteractions.removeFirst()))
                .when(etbTokenTargetService).processNextETBSpellTargetTrigger(gameData);

        service.putWaitingTriggers(gameData);

        assertThat(begun).hasSize(2);
        assertThat(begun.getFirst()).isSameAs(ofActive);
        assertThat(begun.getLast()).isSameAs(ofNonactive);
    }

    private static PermanentChoiceContext.ETBSpellTargetTrigger spellTarget(UUID controllerId) {
        Card source = new Card();
        StackEntry record = TestStackDoor.triggered(source, controllerId, "Test trigger", List.of());
        return new PermanentChoiceContext.ETBSpellTargetTrigger(source, controllerId, List.of(), null, false,
                UUID.randomUUID(), record);
    }

    @Test
    @DisplayName("Abilities that make each other trigger without end are reported, not looped over forever")
    void endlessTriggersAreReported() {
        gameData.stack.add(trigger(active));
        doAnswer(invocation -> false).when(triggeredAbilityQueueService).beginTriggerOrder(gameData);

        assertThatThrownBy(() -> service.putWaitingTriggers(gameData)).isInstanceOf(IllegalStateException.class);
        verify(playerInputService, never()).processNextMayAbility(gameData);
    }
}
