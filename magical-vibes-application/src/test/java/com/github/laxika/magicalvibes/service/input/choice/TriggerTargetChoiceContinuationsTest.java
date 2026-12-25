package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.ETBTokenTargetService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.GraveyardTargetingService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceTriggerHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.TargetabilityService;
import com.github.laxika.magicalvibes.service.trigger.StackedModalTriggerService;
import com.github.laxika.magicalvibes.service.trigger.TriggerChoiceService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Permanent choice continuations: trigger targets at the stack door and a parked resolution's target")
class TriggerTargetChoiceContinuationsTest {

    private GameData gameData;
    private Player alice;
    private Player bob;
    private TriggeredAbilityQueueService triggeredAbilityQueueService;
    private ETBTokenTargetService etbTokenTargetService;
    private PlayerInputService playerInputService;
    private GameQueryService gameQueryService;
    private ChosenTargetNames chosenTargetNames;

    @BeforeEach
    void setUp() {
        alice = new Player(UUID.randomUUID(), "Alice");
        bob = new Player(UUID.randomUUID(), "Bob");
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
        gameData.playerIds.add(alice.getId());
        gameData.playerIds.add(bob.getId());
        gameData.orderedPlayerIds.add(alice.getId());
        gameData.orderedPlayerIds.add(bob.getId());
        gameData.playerIdToName.put(alice.getId(), "Alice");
        gameData.playerIdToName.put(bob.getId(), "Bob");
        triggeredAbilityQueueService = mock(TriggeredAbilityQueueService.class);
        etbTokenTargetService = mock(ETBTokenTargetService.class);
        playerInputService = mock(PlayerInputService.class);
        gameQueryService = mock(GameQueryService.class);
        chosenTargetNames = new ChosenTargetNames(gameQueryService);
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private void awaitSomething() {
        gameData.interaction.beginInteraction(new PendingInteraction.ColorChoice(alice.getId(), null, null, null,
                List.of("A"), "Next"));
    }

    private PermanentChoiceContext.DayNightTransformAttachment dayNightAttachment() {
        return new PermanentChoiceContext.DayNightTransformAttachment(UUID.randomUUID(), alice.getId());
    }

    @Test
    @DisplayName("Names a player target by the player's name")
    void namesPlayerTarget() {
        assertThat(chosenTargetNames.of(gameData, bob.getId()).toString()).contains("Bob");
    }

    @Nested
    @DisplayName("A trigger's target, chooser or attachment")
    class TriggerTargets {

        private GraveyardTargetingService graveyardTargetingService;
        private StackedModalTriggerService stackedModalTriggerService;
        private TriggerChoiceService triggerChoiceService;
        private TriggerTargetChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            graveyardTargetingService = mock(GraveyardTargetingService.class);
            stackedModalTriggerService = mock(StackedModalTriggerService.class);
            triggerChoiceService = mock(TriggerChoiceService.class);
            continuation = new TriggerTargetChoiceContinuation(chosenTargetNames, triggeredAbilityQueueService,
                    mock(TriggeredAbilityStackService.class), triggerChoiceService, etbTokenTargetService,
                    mock(PermanentChoiceTriggerHandlerService.class), stackedModalTriggerService,
                    graveyardTargetingService, mock(TargetabilityService.class), playerInputService,
                    gameQueryService, mock(GameLogService.class));
        }

        private PermanentChoiceContext.TriggerTargetChoice opponentChoosesTarget() {
            return new PermanentChoiceContext.TriggerTargetChoice(TestStackDoor.triggered(card("Karplusan Minotaur"),
                    alice.getId(), "Coin flip", List.of(DealDamageEffect.toAnyTargetOfAnOpponentsChoice(1))));
        }

        private PermanentChoiceContext.TargetPlayerGraveyardCardsTrigger graveyardCardsTrigger() {
            return new PermanentChoiceContext.TargetPlayerGraveyardCardsTrigger(card("Loaming Shaman"),
                    alice.getId(), new StackEntry(new Card(), alice.getId()), null);
        }

        @Test
        @DisplayName("Refuses the ability's controller as the opponent who chooses its target")
        void refusesControllerAsChooser() {
            assertThatThrownBy(() -> continuation.validate(gameData, alice, opponentChoosesTarget(), alice.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Invalid player choice");
        }

        @Test
        @DisplayName("Refuses a chooser who is no longer in the game")
        void refusesChooserNotInGame() {
            assertThatThrownBy(() -> continuation.validate(gameData, alice, opponentChoosesTarget(),
                    UUID.randomUUID()))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Accepts an opponent as the chooser")
        void acceptsOpponentAsChooser() {
            continuation.validate(gameData, alice, opponentChoosesTarget(), bob.getId());
        }

        @Test
        @DisplayName("The opponent chosen to choose the target is recorded, then the answer ends")
        void chosenOpponentIsRecorded() {
            var choice = opponentChoosesTarget();

            assertThat(continuation.apply(gameData, alice, choice, bob.getId())).isEqualTo(Epilogue.FINISH);

            verify(triggerChoiceService).chooseChooser(gameData, choice.triggerRecord(), bob.getId());
        }

        @Test
        @DisplayName("A target player whose graveyard holds no matching card ends as the card choice would")
        void targetPlayerWithNoMatchingCardsEnds() {
            Epilogue ending = continuation.apply(gameData, alice, graveyardCardsTrigger(), bob.getId());

            assertThat(ending).isEqualTo(Epilogue.FINISH);
            verify(graveyardTargetingService).chooseTargetPlayersGraveyardCards(eq(gameData), eq(bob.getId()),
                    any());
        }

        @Test
        @DisplayName("A target player whose graveyard cards are then chosen ends with that choice")
        void targetPlayerWithMatchingCardsAsksForCards() {
            doAnswer(invocation -> {
                awaitSomething();
                return null;
            }).when(graveyardTargetingService).chooseTargetPlayersGraveyardCards(any(), any(), any());

            assertThat(continuation.apply(gameData, alice, graveyardCardsTrigger(), bob.getId()))
                    .isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A stacked modal trigger's target is recorded, then the answer ends")
        void stackedModalTargetRecorded() {
            var context = new PermanentChoiceContext.StackedModalTriggerTarget(UUID.randomUUID(), card("Source"),
                    null);

            assertThat(continuation.apply(gameData, alice, context, bob.getId()))
                    .isEqualTo(Epilogue.FINISH);
            verify(stackedModalTriggerService).recordTargetChosen(gameData, bob.getId(), context);
        }

        @Test
        @DisplayName("The opponent who chooses a spell's mode is recorded, then the answer ends")
        void modeChooserRecorded() {
            var context = new PermanentChoiceContext.ModeChoosingOpponent(UUID.randomUUID(), List.of(bob.getId()));

            assertThat(continuation.apply(gameData, alice, context, bob.getId()))
                    .isEqualTo(Epilogue.FINISH);
            verify(stackedModalTriggerService).recordModeChooser(gameData, bob.getId(), context);
        }

        @Test
        @DisplayName("A trigger's one target puts it on the stack and ends the answer")
        void oneTargetIsRecorded() {
            var target = new PermanentChoiceContext.TriggerTargetChoice(
                    TestStackDoor.triggered(card("Source"), alice.getId(), "Trigger", List.of()));

            assertThat(continuation.apply(gameData, alice, target, bob.getId())).isEqualTo(Epilogue.FINISH);

            verify(triggerChoiceService).chooseTargets(gameData, target.triggerRecord(), List.of(bob.getId()));
        }

        @Test
        @DisplayName("A day/night Aura's player attachment asks the next queued attachment before anything else")
        void dayNightAttachmentAsksNext() {
            doAnswer(invocation -> {
                awaitSomething();
                return null;
            }).when(triggeredAbilityQueueService).processNextDayNightTriggerTarget(gameData);

            assertThat(continuation.apply(gameData, alice, dayNightAttachment(), bob.getId()))
                    .isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A day/night Aura's player attachment ends when the next queued attachment asks nothing")
        void dayNightAttachmentEndsWhenTheNextAsksNothing() {
            gameData.queueInteraction(dayNightAttachment());

            assertThat(continuation.apply(gameData, alice, dayNightAttachment(), bob.getId()))
                    .isEqualTo(Epilogue.FINISH);
            verify(triggeredAbilityQueueService).processNextDayNightTriggerTarget(gameData);
        }

        @Test
        @DisplayName("Puca's Mischief with no opponent permanent left does nothing and ends")
        void pucasMischiefWithNoOpponentTargetEnds() {
            var context = new PermanentChoiceContext.PucasMischiefOwnTarget(card("Puca's Mischief"), alice.getId(),
                    List.of(), null, new StackEntry(new Card(), alice.getId()));

            assertThat(continuation.apply(gameData, alice, context, UUID.randomUUID()))
                    .isEqualTo(Epilogue.FINISH);
            verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(), any(), any(String.class));
        }
    }

    @Nested
    @DisplayName("A parked resolution's target chosen as it resolves")
    class ParkedResolutionTargets {

        private ParkedResolutionTargetContinuation continuation;

        @BeforeEach
        void setUp() {
            continuation = new ParkedResolutionTargetContinuation(chosenTargetNames,
                    gameQueryService, mock(GameLogService.class));
        }

        @Test
        @DisplayName("Refuses the answer when no resolution is parked for it")
        void refusesWithoutParkedResolution() {
            var context = new PermanentChoiceContext.RandomOpponentDamageChoice(card("Source"), alice.getId());

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, bob.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("No effect is waiting for this choice");
        }

        @Test
        @DisplayName("The chosen target goes on the parked entry, which the ending then resumes")
        void targetsParkedEntryAndResumes() {
            StackEntry entry = new StackEntry(new Card(), alice.getId());
            gameData.pendingEffectResolutionEntry = entry;
            gameData.pendingEffectResolutionIndex = 1;
            continuation.validate(gameData, alice,
                    new PermanentChoiceContext.ResolvingModalTarget(card("Source"), alice.getId()), bob.getId());

            Epilogue ending = continuation.apply(gameData, alice,
                    new PermanentChoiceContext.ResolvingModalTarget(card("Source"), alice.getId()), bob.getId());

            assertThat(ending).isEqualTo(Epilogue.FINISH);
            assertThat(entry.getTargetId()).isEqualTo(bob.getId());
        }

        @Test
        @DisplayName("A copied permanent's choice stops the effect from being run again")
        void copyChoiceClearsRerun() {
            gameData.pendingEffectResolutionEntry = new StackEntry(new Card(), alice.getId());
            gameData.rerunCurrentEffectAfterInteraction = true;

            continuation.apply(gameData, alice, new PermanentChoiceContext.CopyPermanentTargetedBySpell(),
                    UUID.randomUUID());

            assertThat(gameData.rerunCurrentEffectAfterInteraction).isFalse();
        }
    }
}
