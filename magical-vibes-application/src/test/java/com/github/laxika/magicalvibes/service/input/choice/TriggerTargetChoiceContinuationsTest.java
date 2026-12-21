package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.ETBTokenTargetService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.GraveyardTargetingService;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceTriggerHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.input.choice.TriggerTargetQueueSupport.TriggerTargetQueue;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.trigger.StackedModalTriggerService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@DisplayName("Permanent choice continuations: trigger targets at the stack door and a parked resolution's target")
class TriggerTargetChoiceContinuationsTest {

    private GameData gameData;
    private Player alice;
    private Player bob;
    private TriggeredAbilityQueueService triggeredAbilityQueueService;
    private ETBTokenTargetService etbTokenTargetService;
    private PlayerInputService playerInputService;
    private TurnProgressionService turnProgressionService;
    private GameQueryService gameQueryService;
    private TriggerTargetQueueSupport queueSupport;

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
        turnProgressionService = mock(TurnProgressionService.class);
        gameQueryService = mock(GameQueryService.class);
        queueSupport = new TriggerTargetQueueSupport(triggeredAbilityQueueService, etbTokenTargetService,
                playerInputService, turnProgressionService, gameQueryService);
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

    @Nested
    @DisplayName("Going on to the next queued choice")
    class QueueSupport {

        @Test
        @DisplayName("Begins the next ability waiting in the first queue that holds one and ends there")
        void beginsNextQueuedChoice() {
            gameData.queueInteraction(dayNightAttachment());

            Epilogue ending = queueSupport.continueQueuedChoices(gameData, true, Epilogue.MAY_THEN_AUTO_PASS,
                    TriggerTargetQueue.SAGA_CHAPTER, TriggerTargetQueue.DAY_NIGHT_ATTACHMENT);

            assertThat(ending).isEqualTo(Epilogue.NONE);
            verify(triggeredAbilityQueueService).processNextDayNightTriggerTarget(gameData);
            verify(triggeredAbilityQueueService).beginStackDoorChoices(gameData);
            verify(triggeredAbilityQueueService, never()).processNextSagaChapterTarget(any());
        }

        @Test
        @DisplayName("Asks the next queued \"you may\" when no queue holds an ability and that is asked for")
        void asksQueuedMayWhenNothingQueued() {
            gameData.pendingMayAbilities.add(mock(PendingMayAbility.class));

            Epilogue ending = queueSupport.continueQueuedChoices(gameData, true, Epilogue.MAY_THEN_AUTO_PASS,
                    TriggerTargetQueue.ETB_SPELL_TARGET);

            assertThat(ending).isEqualTo(Epilogue.NONE);
            verify(playerInputService).processNextMayAbility(gameData);
        }

        @Test
        @DisplayName("Ends with the given epilogue when nothing is queued and no \"you may\" is to be asked")
        void endsWithGivenEpilogue() {
            gameData.pendingMayAbilities.add(mock(PendingMayAbility.class));

            Epilogue ending = queueSupport.continueQueuedChoices(gameData, false,
                    Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES, TriggerTargetQueue.SPELL_GRAVEYARD_TARGET);

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES);
            verifyNoInteractions(playerInputService, triggeredAbilityQueueService);
        }

        @Test
        @DisplayName("A multi-target enters ability that asked nothing lets the epilogue run")
        void multiTargetEntersAbilityThatAskedNothingFallsThrough() {
            gameData.queueInteraction(mock(PermanentChoiceContext.ETBTokenMultiTargetTrigger.class));

            Epilogue ending = queueSupport.continueQueuedChoices(gameData, false, Epilogue.MAY_THEN_AUTO_PASS,
                    TriggerTargetQueue.ETB_TOKEN_MULTI_TARGET);

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            verify(etbTokenTargetService).processNextETBTokenMultiTargetTrigger(gameData);
        }

        @Test
        @DisplayName("A multi-target enters ability that asked for its target ends there")
        void multiTargetEntersAbilityThatAskedEnds() {
            gameData.queueInteraction(mock(PermanentChoiceContext.ETBTokenMultiTargetTrigger.class));
            doAnswer(invocation -> {
                awaitSomething();
                return null;
            }).when(etbTokenTargetService).processNextETBTokenMultiTargetTrigger(gameData);

            Epilogue ending = queueSupport.continueQueuedChoices(gameData, false, Epilogue.MAY_THEN_AUTO_PASS,
                    TriggerTargetQueue.ETB_TOKEN_MULTI_TARGET);

            assertThat(ending).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("Puca's Mischief's queue begins its next ability through the turn's step triggers")
        void pucasMischiefQueueBeginsThroughTurnProgression() {
            queueSupport.beginNext(gameData, TriggerTargetQueue.PUCAS_MISCHIEF);

            verify(turnProgressionService).processNextPucasMischiefTarget(gameData);
        }

        @Test
        @DisplayName("Names a player target by the player's name")
        void namesPlayerTarget() {
            assertThat(queueSupport.targetDisplayName(gameData, bob.getId()).toString()).contains("Bob");
        }
    }

    @Nested
    @DisplayName("A trigger's target, chooser or attachment")
    class TriggerTargets {

        private GraveyardTargetingService graveyardTargetingService;
        private StackedModalTriggerService stackedModalTriggerService;
        private TriggerTargetChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            graveyardTargetingService = mock(GraveyardTargetingService.class);
            stackedModalTriggerService = mock(StackedModalTriggerService.class);
            continuation = new TriggerTargetChoiceContinuation(queueSupport, triggeredAbilityQueueService,
                    mock(TriggeredAbilityStackService.class), etbTokenTargetService,
                    mock(PermanentChoiceTriggerHandlerService.class), stackedModalTriggerService,
                    graveyardTargetingService, mock(TargetLegalityService.class), playerInputService,
                    gameQueryService, mock(GameLogService.class));
        }

        private PermanentChoiceContext.ChooseOpponentToChooseTriggerTarget opponentChoosesTarget() {
            return new PermanentChoiceContext.ChooseOpponentToChooseTriggerTarget(
                    new PermanentChoiceContext.AttackTriggerTarget(card("Karplusan Minotaur"), alice.getId(),
                            List.of(), null, null, null, null, null));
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
        @DisplayName("The chosen opponent's target choice is queued first and begun")
        void chosenOpponentChoosesTargetNext() {
            doAnswer(invocation -> {
                awaitSomething();
                return null;
            }).when(triggeredAbilityQueueService).processNextAttackTriggerTarget(gameData);

            Epilogue ending = continuation.apply(gameData, alice, opponentChoosesTarget(), bob.getId());

            assertThat(ending).isEqualTo(Epilogue.NONE);
            PermanentChoiceContext.AttackTriggerTarget queued =
                    gameData.peekPendingInteraction(PermanentChoiceContext.AttackTriggerTarget.class);
            assertThat(queued.choosingPlayerId()).isEqualTo(bob.getId());
        }

        @Test
        @DisplayName("A target player whose graveyard holds no matching card ends as the card choice would")
        void targetPlayerWithNoMatchingCardsEnds() {
            Epilogue ending = continuation.apply(gameData, alice, graveyardCardsTrigger(), bob.getId());

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES);
            verify(graveyardTargetingService).chooseTargetPlayersGraveyardCards(eq(gameData), eq(bob.getId()),
                    any());
        }

        @Test
        @DisplayName("A target player with no matching card lets the next graveyard-target ability be asked")
        void targetPlayerWithNoMatchingCardsBeginsNextGraveyardTrigger() {
            gameData.queueInteraction(mock(PermanentChoiceContext.SpellGraveyardTargetTrigger.class));

            Epilogue ending = continuation.apply(gameData, alice, graveyardCardsTrigger(), bob.getId());

            assertThat(ending).isEqualTo(Epilogue.NONE);
            verify(triggeredAbilityQueueService).processNextSpellGraveyardTargetTrigger(gameData);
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
                    .isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            verify(stackedModalTriggerService).recordTargetChosen(gameData, bob.getId(), context);
        }

        @Test
        @DisplayName("The opponent who chooses a spell's mode is recorded, then the answer ends")
        void modeChooserRecorded() {
            var context = new PermanentChoiceContext.ModeChoosingOpponent(UUID.randomUUID(), List.of(bob.getId()));

            assertThat(continuation.apply(gameData, alice, context, bob.getId()))
                    .isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            verify(stackedModalTriggerService).recordModeChooser(gameData, bob.getId(), context);
        }

        @Test
        @DisplayName("A day/night Aura's player attachment asks the next queued attachment")
        void dayNightAttachmentAsksNext() {
            gameData.queueInteraction(dayNightAttachment());

            assertThat(continuation.apply(gameData, alice, dayNightAttachment(), bob.getId()))
                    .isEqualTo(Epilogue.NONE);
            verify(triggeredAbilityQueueService).processNextDayNightTriggerTarget(gameData);
        }

        @Test
        @DisplayName("Puca's Mischief with no opponent permanent left does nothing and ends")
        void pucasMischiefWithNoOpponentTargetEnds() {
            var context = new PermanentChoiceContext.PucasMischiefOwnTarget(card("Puca's Mischief"), alice.getId(),
                    List.of(), null, new StackEntry(new Card(), alice.getId()));

            assertThat(continuation.apply(gameData, alice, context, UUID.randomUUID()))
                    .isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(), any(String.class));
        }
    }

    @Nested
    @DisplayName("A parked resolution's target chosen as it resolves")
    class ParkedResolutionTargets {

        private EffectResolutionService effectResolutionService;
        private ParkedResolutionTargetContinuation continuation;

        @BeforeEach
        void setUp() {
            effectResolutionService = mock(EffectResolutionService.class);
            continuation = new ParkedResolutionTargetContinuation(effectResolutionService, queueSupport,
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
        @DisplayName("The chosen target goes on the parked entry, which resumes, then the answer ends")
        void targetsParkedEntryAndResumes() {
            StackEntry entry = new StackEntry(new Card(), alice.getId());
            gameData.pendingEffectResolutionEntry = entry;
            gameData.pendingEffectResolutionIndex = 1;
            continuation.validate(gameData, alice,
                    new PermanentChoiceContext.ResolvingModalTarget(card("Source"), alice.getId()), bob.getId());

            Epilogue ending = continuation.apply(gameData, alice,
                    new PermanentChoiceContext.ResolvingModalTarget(card("Source"), alice.getId()), bob.getId());

            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
            assertThat(entry.getTargetId()).isEqualTo(bob.getId());
            verify(effectResolutionService).resolveEffectsFrom(gameData, entry, 1);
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

        @Test
        @DisplayName("Ends with nothing when the resumed entry asks something")
        void endsWithNothingWhenResumeAsks() {
            gameData.pendingEffectResolutionEntry = new StackEntry(new Card(), alice.getId());
            doAnswer(invocation -> {
                awaitSomething();
                return null;
            }).when(effectResolutionService).resolveEffectsFrom(any(), any(), anyInt());

            assertThat(continuation.apply(gameData, alice,
                    new PermanentChoiceContext.RandomOpponentDamageChoice(card("Source"), alice.getId()),
                    bob.getId())).isEqualTo(Epilogue.NONE);
        }
    }
}
