package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardOrderContext;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.TurnFaceUpRequest;
import com.github.laxika.magicalvibes.model.YesNoContext;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.normalfx.VotingSupport;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceHandlerService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceTriggerHandlerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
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

@DisplayName("ChoiceContinuationRegistry")
class ChoiceContinuationRegistryTest {

    private InputCompletionService inputCompletionService;
    private PermanentChoiceHandlerService permanentChoiceHandlerService;
    private PermanentChoiceTriggerHandlerService permanentChoiceTriggerHandlerService;
    private VotingSupport votingSupport;
    private ChoiceContinuationRegistry registry;
    private GameData gameData;
    private Player alice;
    private Player bob;

    @BeforeEach
    void setUp() {
        inputCompletionService = mock(InputCompletionService.class);
        permanentChoiceHandlerService = mock(PermanentChoiceHandlerService.class);
        permanentChoiceTriggerHandlerService = mock(PermanentChoiceTriggerHandlerService.class);
        votingSupport = mock(VotingSupport.class);
        registry = new ChoiceContinuationRegistry(() -> inputCompletionService, () -> permanentChoiceHandlerService,
                () -> permanentChoiceTriggerHandlerService, () -> votingSupport);
        alice = new Player(UUID.randomUUID(), "Alice");
        bob = new Player(UUID.randomUUID(), "Bob");
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
    }

    private PendingInteraction.ColorChoice listChoice(ChoiceContext context, List<String> keys,
                                                      List<String> disabled) {
        return new PendingInteraction.ColorChoice(alice.getId(), null, null, context, keys, "Choose", disabled);
    }

    private static ChoiceContext.MadnessCostChoice madnessCost() {
        return new ChoiceContext.MadnessCostChoice(UUID.randomUUID(), null, "{B}", "{2}");
    }

    @Nested
    @DisplayName("Registering continuations")
    class Registering {

        @Test
        @DisplayName("Answers only the context types its continuations name")
        void answersOnlyRegisteredContextTypes() {
            RecordingListContinuation continuation = new RecordingListContinuation(Epilogue.FINISH);
            registry.register(continuation);
            var unregistered = listChoice(new ChoiceContext.TurnFaceUpCostChoice(TurnFaceUpRequest.of(UUID.randomUUID())),
                    List.of("NATIVE", "GRANTED"), List.of());
            gameData.interaction.beginInteraction(unregistered);

            assertThatThrownBy(() -> registry.completeList(gameData, alice, unregistered, "NATIVE"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageStartingWith("No choice continuation for");

            assertThat(gameData.interaction.activeInteraction()).isSameAs(unregistered);
            assertThat(continuation.answers).isEmpty();
            assertThat(registry.size()).isEqualTo(1);
        }

        @Test
        @DisplayName("A second continuation for the same context type is refused")
        void duplicateRegistrationThrows() {
            registry.register(new RecordingListContinuation(Epilogue.FINISH));

            assertThatThrownBy(() -> registry.register(new RecordingListContinuation(Epilogue.NONE)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Two continuations for");
        }
    }

    @Nested
    @DisplayName("Completing a list choice")
    class ListChoices {

        @Test
        @DisplayName("Another player's answer is refused and the same prompt stays awaited")
        void nonDeciderIsRefused() {
            RecordingListContinuation continuation = new RecordingListContinuation(Epilogue.FINISH);
            registry.register(continuation);
            var choice = listChoice(madnessCost(), List.of("{B}", "{2}"), List.of());
            gameData.interaction.beginInteraction(choice);
            UUID decision = gameData.interaction.activeDecisionId();

            assertThatThrownBy(() -> registry.completeList(gameData, bob, choice, "{B}"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Not your turn to choose");

            assertThat(gameData.interaction.activeInteraction()).isSameAs(choice);
            assertThat(gameData.interaction.activeDecisionId()).isEqualTo(decision);
            assertThat(continuation.answers).isEmpty();
            verify(inputCompletionService, never()).end(any(), any());
        }

        @Test
        @DisplayName("A key the prompt didn't list is refused and the same prompt stays awaited")
        void unlistedKeyIsRefused() {
            RecordingListContinuation continuation = new RecordingListContinuation(Epilogue.FINISH);
            registry.register(continuation);
            var choice = listChoice(madnessCost(), List.of("{B}", "{2}"), List.of());
            gameData.interaction.beginInteraction(choice);
            UUID decision = gameData.interaction.activeDecisionId();

            assertThatThrownBy(() -> registry.completeList(gameData, alice, choice, "BURN"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Invalid choice: BURN");

            assertThat(gameData.interaction.activeInteraction()).isSameAs(choice);
            assertThat(gameData.interaction.activeDecisionId()).isEqualTo(decision);
            assertThat(continuation.answers).isEmpty();
        }

        @Test
        @DisplayName("A refusal from the continuation's own check keeps the same prompt awaited")
        void validateFailureKeepsPrompt() {
            RecordingListContinuation continuation = new RecordingListContinuation(Epilogue.FINISH);
            continuation.refuse = true;
            registry.register(continuation);
            var choice = listChoice(madnessCost(), List.of("{B}", "{2}"), List.of());
            gameData.interaction.beginInteraction(choice);
            UUID decision = gameData.interaction.activeDecisionId();

            assertThatThrownBy(() -> registry.completeList(gameData, alice, choice, "{2}"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Refused");

            assertThat(gameData.interaction.activeInteraction()).isSameAs(choice);
            assertThat(gameData.interaction.activeDecisionId()).isEqualTo(decision);
            assertThat(continuation.answers).isEmpty();
        }

        @Test
        @DisplayName("A legal answer is applied after the prompt is cleared, with its key and index, then ended")
        void legalAnswerIsAppliedAfterClearThenEnded() {
            RecordingListContinuation continuation = new RecordingListContinuation(Epilogue.FINISH);
            registry.register(continuation);
            var choice = listChoice(madnessCost(), List.of("{B}", "{2}"), List.of());
            gameData.interaction.beginInteraction(choice);

            registry.completeList(gameData, alice, choice, "{2}");

            assertThat(continuation.answers).containsExactly(new ListAnswer("{2}", 1, choice));
            assertThat(continuation.awaitingWhenApplied).containsExactly(false);
            assertThat(gameData.interaction.activeInteraction()).isNull();
            verify(inputCompletionService).end(gameData, Epilogue.FINISH);
        }

        @ParameterizedTest(name = "{0}")
        @EnumSource(Epilogue.class)
        @DisplayName("The answer ends with the epilogue the continuation names")
        void endsWithNamedEpilogue(Epilogue epilogue) {
            registry.register(new RecordingListContinuation(epilogue));
            var choice = listChoice(madnessCost(), List.of("{B}", "{2}"), List.of());
            gameData.interaction.beginInteraction(choice);

            registry.completeList(gameData, alice, choice, "{B}");

            verify(inputCompletionService).end(gameData, epilogue);
        }
    }

    @Nested
    @DisplayName("Checking a list answer's key")
    class ListedKeys {

        @Test
        @DisplayName("A greyed-out cost the caster can't pay is an illegal answer")
        void disabledOptionIllegalWhereDeclared() {
            var choice = listChoice(new ChoiceContext.CastAlternativeCostChoice(null, null),
                    List.of("Mana cost", "Free"), List.of("Mana cost"));

            assertThatThrownBy(() -> ChoiceContinuationRegistry.requireListedKey(choice, "Mana cost"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Option cannot be chosen: Mana cost");
            ChoiceContinuationRegistry.requireListedKey(choice, "Free");
        }

        @Test
        @DisplayName("A greyed-out option stays answerable where it is only advice")
        void disabledOptionAnswerableElsewhere() {
            var choice = listChoice(madnessCost(), List.of("{B}", "{2}"), List.of("{B}"));

            ChoiceContinuationRegistry.requireListedKey(choice, "{B}");
        }

        @Test
        @DisplayName("A typed card name is accepted where a card is named")
        void typedNameAcceptedForNameChoice() {
            var choice = listChoice(new ChoiceContext.CardNameChoice(null, alice.getId(), List.of()),
                    List.of("Grizzly Bears"), List.of());

            ChoiceContinuationRegistry.requireListedKey(choice, "Llanowar Elves");
        }
    }

    @Nested
    @DisplayName("Completing a permanent choice")
    class PermanentChoices {

        @Test
        @DisplayName("An id the prompt didn't offer is refused with the prompt's own reason, and the prompt stays")
        void unofferedIdIsRefused() {
            RecordingPermanentContinuation continuation = new RecordingPermanentContinuation(false);
            registry.register(continuation);
            UUID offered = UUID.randomUUID();
            UUID other = UUID.randomUUID();
            var context = new PermanentChoiceContext.CipherEncode();
            var choice = new PendingInteraction.PermanentChoice(alice.getId(), List.of(offered), List.of(), context,
                    "Choose");
            gameData.interaction.beginInteraction(choice);
            when(permanentChoiceTriggerHandlerService.rejectedChoiceMessage(gameData, context, other))
                    .thenReturn("Invalid permanent: " + other);

            assertThatThrownBy(() -> registry.completePermanent(gameData, alice, choice, other))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Invalid permanent: " + other);

            assertThat(gameData.interaction.activeInteraction()).isSameAs(choice);
            assertThat(continuation.answers).isEmpty();
        }

        @Test
        @DisplayName("A legal answer clears the prompt before it is applied")
        void legalAnswerClearsThePrompt() {
            RecordingPermanentContinuation continuation = new RecordingPermanentContinuation(false);
            registry.register(continuation);
            UUID offered = UUID.randomUUID();
            var context = new PermanentChoiceContext.CipherEncode();
            var choice = new PendingInteraction.PermanentChoice(alice.getId(), List.of(offered), List.of(), context,
                    "Choose");
            gameData.interaction.beginInteraction(choice);

            registry.completePermanent(gameData, alice, choice, offered);

            assertThat(continuation.answers).containsExactly(offered);
            assertThat(gameData.interaction.activeInteraction()).isNull();
            verify(inputCompletionService).end(gameData, Epilogue.FINISH);
        }

        @Test
        @DisplayName("A killing answer stopped for a death replacement question is stored for replay and not ended")
        void killingAnswerStoppedIsStoredAndNotEnded() {
            RecordingPermanentContinuation continuation = new RecordingPermanentContinuation(true);
            registry.register(continuation);
            UUID offered = UUID.randomUUID();
            var choice = new PendingInteraction.PermanentChoice(alice.getId(), List.of(offered), List.of(),
                    new PermanentChoiceContext.CipherEncode(), "Choose");
            gameData.interaction.beginInteraction(choice);
            when(permanentChoiceHandlerService.runAskingDeathReplacementsFirst(eq(gameData), any(), any()))
                    .thenReturn(true);

            registry.completePermanent(gameData, alice, choice, offered);

            verify(permanentChoiceHandlerService).runAskingDeathReplacementsFirst(eq(gameData), any(),
                    eq(new GameData.ContinuationReplay(alice, choice, offered)));
            verify(inputCompletionService, never()).end(any(), any());
        }

        @Test
        @DisplayName("A killing answer not stopped is applied inside the death replacement wrapper, then ended")
        void killingAnswerNotStoppedIsEnded() {
            RecordingPermanentContinuation continuation = new RecordingPermanentContinuation(true);
            registry.register(continuation);
            UUID offered = UUID.randomUUID();
            var choice = new PendingInteraction.PermanentChoice(alice.getId(), List.of(offered), List.of(),
                    new PermanentChoiceContext.CipherEncode(), "Choose");
            gameData.interaction.beginInteraction(choice);
            doAnswer(invocation -> {
                invocation.<Runnable>getArgument(1).run();
                return false;
            }).when(permanentChoiceHandlerService).runAskingDeathReplacementsFirst(eq(gameData), any(), any());

            registry.completePermanent(gameData, alice, choice, offered);

            assertThat(continuation.answers).containsExactly(offered);
            verify(inputCompletionService).end(gameData, Epilogue.FINISH);
        }

        @Test
        @DisplayName("A declined choice is given to its continuation as no id, after the clear, then ended")
        void declinedChoiceIsAppliedAsNoId() {
            RecordingPermanentContinuation continuation = new RecordingPermanentContinuation(false);
            registry.register(continuation);
            var choice = new PendingInteraction.PermanentChoice(alice.getId(), List.of(UUID.randomUUID()), List.of(),
                    new PermanentChoiceContext.CipherEncode(), "Choose");
            gameData.interaction.beginInteraction(choice);

            registry.completePermanentDeclined(gameData, alice, choice);

            assertThat(continuation.answers).containsExactly((UUID) null);
            assertThat(gameData.interaction.activeInteraction()).isNull();
            verify(inputCompletionService).end(gameData, Epilogue.FINISH);
        }

        @Test
        @DisplayName("Only the deciding player may decline a choice; the prompt stays")
        void declineByAnotherPlayerIsRefused() {
            RecordingPermanentContinuation continuation = new RecordingPermanentContinuation(false);
            registry.register(continuation);
            var choice = new PendingInteraction.PermanentChoice(alice.getId(), List.of(UUID.randomUUID()), List.of(),
                    new PermanentChoiceContext.CipherEncode(), "Choose");
            gameData.interaction.beginInteraction(choice);

            assertThatThrownBy(() -> registry.completePermanentDeclined(gameData, bob, choice))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Not your turn to choose");

            assertThat(continuation.answers).isEmpty();
            assertThat(gameData.interaction.activeInteraction()).isSameAs(choice);
        }

        @Test
        @DisplayName("Applying a stored answer again skips every check and the clear, then ends it")
        void reapplySkipsValidation() {
            RecordingPermanentContinuation continuation = new RecordingPermanentContinuation(false);
            continuation.refuse = true;
            registry.register(continuation);
            UUID chosen = UUID.randomUUID();
            var choice = new PendingInteraction.PermanentChoice(alice.getId(), List.of(), List.of(),
                    new PermanentChoiceContext.CipherEncode(), "Choose");
            var unrelated = listChoice(madnessCost(), List.of("{B}"), List.of());
            gameData.interaction.beginInteraction(unrelated);

            registry.reapply(gameData, new GameData.ContinuationReplay(bob, choice, chosen));

            assertThat(continuation.answers).containsExactly(chosen);
            assertThat(gameData.interaction.activeInteraction()).isSameAs(unrelated);
            verify(inputCompletionService).end(gameData, Epilogue.FINISH);
        }
    }

    @Nested
    @DisplayName("Completing a multi-permanent choice")
    class MultiPermanentChoices {

        private final UUID first = UUID.randomUUID();
        private final UUID second = UUID.randomUUID();
        private final UUID third = UUID.randomUUID();

        private PendingInteraction.MultiPermanentChoice begin(MultiPermanentChoiceContext context, int maxCount) {
            var choice = new PendingInteraction.MultiPermanentChoice(alice.getId(), List.of(first, second, third),
                    maxCount, context, "Choose");
            gameData.interaction.beginInteraction(choice);
            return choice;
        }

        @Test
        @DisplayName("A shape the prompt doesn't allow is refused and the same prompt stays awaited")
        void badShapesAreRefused() {
            RecordingMultiContinuation continuation = new RecordingMultiContinuation();
            registry.register(continuation);
            var choice = begin(new MultiPermanentChoiceContext.TapPermanentsForAmount("Source", 2), 2);
            UUID decision = gameData.interaction.activeDecisionId();

            assertThatThrownBy(() -> registry.completeMultiPermanent(gameData, alice, choice, List.of(first)))
                    .hasMessage("Must select exactly 2 permanents");
            assertThatThrownBy(() -> registry.completeMultiPermanent(gameData, alice, choice,
                    List.of(first, second, third)))
                    .hasMessage("Too many permanents selected: 3 > 2");
            assertThatThrownBy(() -> registry.completeMultiPermanent(gameData, alice, choice, List.of(first, first)))
                    .hasMessage("Duplicate permanent IDs in selection");
            UUID stranger = UUID.randomUUID();
            assertThatThrownBy(() -> registry.completeMultiPermanent(gameData, alice, choice,
                    List.of(first, stranger)))
                    .hasMessage("Invalid selection: " + stranger);
            assertThatThrownBy(() -> registry.completeMultiPermanent(gameData, bob, choice, List.of(first, second)))
                    .hasMessage("Not your turn to choose");

            assertThat(gameData.interaction.activeInteraction()).isSameAs(choice);
            assertThat(gameData.interaction.activeDecisionId()).isEqualTo(decision);
            assertThat(continuation.answers).isEmpty();
        }

        @Test
        @DisplayName("No answer at all is applied as choosing none where none is allowed")
        void nullAnswerIsNone() {
            RecordingMultiContinuation continuation = new RecordingMultiContinuation();
            registry.register(continuation);
            var choice = begin(new MultiPermanentChoiceContext.TapChosenPermanents("Source"), 2);

            registry.completeMultiPermanent(gameData, alice, choice, null);

            assertThat(continuation.answers).containsExactly(List.of());
            assertThat(gameData.interaction.activeInteraction()).isNull();
            verify(inputCompletionService).end(gameData, Epilogue.FINISH);
        }
    }

    @Nested
    @DisplayName("Holding a vote for an additional vote")
    class AdditionalVotes {

        private VoteRecorder continuation;
        private PendingInteraction.ColorChoice vote;

        @BeforeEach
        void beginVote() {
            continuation = new VoteRecorder();
            registry.register(continuation);
            vote = listChoice(new ChoiceContext.VoteChoice(alice.getId(), List.of(bob.getId()), List.of(),
                    List.of("Grace", "Condemnation"), false, "Council's Judgment"),
                    List.of("Grace", "Condemnation"), List.of());
            gameData.interaction.beginInteraction(vote);
        }

        @Test
        @DisplayName("A vote whose voter is offered another vote is held: not applied, not cleared, not ended")
        void heldVoteIsNotApplied() {
            when(votingSupport.offerAdditionalVote(gameData, alice.getId(), vote, "Grace", List.of()))
                    .thenReturn(true);

            registry.completeList(gameData, alice, vote, "Grace");

            assertThat(continuation.keys).isEmpty();
            assertThat(gameData.interaction.activeInteraction()).isSameAs(vote);
            verify(inputCompletionService, never()).end(any(), any());
        }

        @Test
        @DisplayName("A vote whose voter may not vote again is applied and ended")
        void voteWithoutOfferIsApplied() {
            registry.completeList(gameData, alice, vote, "Condemnation");

            verify(votingSupport).offerAdditionalVote(gameData, alice.getId(), vote, "Condemnation", List.of());
            assertThat(continuation.keys).containsExactly("Condemnation");
            assertThat(gameData.interaction.activeInteraction()).isNull();
            verify(inputCompletionService).end(gameData, Epilogue.FINISH);
        }

        @Test
        @DisplayName("A refused vote is never offered another vote")
        void refusedVoteIsNotOffered() {
            assertThatThrownBy(() -> registry.completeList(gameData, alice, vote, "Mercy"))
                    .hasMessage("Invalid choice: Mercy");

            verify(votingSupport, never()).offerAdditionalVote(any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("An answer to a choice that is no vote is never offered another vote")
        void nonVoteIsNotOffered() {
            registry.register(new RecordingListContinuation(Epilogue.FINISH));
            var choice = listChoice(madnessCost(), List.of("{B}", "{2}"), List.of());
            gameData.interaction.beginInteraction(choice);

            registry.completeList(gameData, alice, choice, "{B}");

            verify(votingSupport, never()).offerAdditionalVote(any(), any(), any(), any(), any());
        }
    }

    /** Records each vote it applies. */
    private static final class VoteRecorder implements ListChoiceContinuation<ChoiceContext.VoteChoice> {

        private final List<String> keys = new ArrayList<>();

        @Override
        public Set<Class<? extends ChoiceContext.VoteChoice>> contextTypes() {
            return Set.of(ChoiceContext.VoteChoice.class);
        }

        @Override
        public Epilogue apply(GameData gameData, Player player, ChoiceContext.VoteChoice context, ListAnswer answer) {
            keys.add(answer.key());
            return Epilogue.FINISH;
        }
    }

    /** Records each answer it applies, and whether the prompt was still awaited then. */
    private final class RecordingListContinuation
            implements ListChoiceContinuation<ChoiceContext.MadnessCostChoice> {

        private final Epilogue epilogue;
        private final List<ListAnswer> answers = new ArrayList<>();
        private final List<Boolean> awaitingWhenApplied = new ArrayList<>();
        private boolean refuse;

        private RecordingListContinuation(Epilogue epilogue) {
            this.epilogue = epilogue;
        }

        @Override
        public Set<Class<? extends ChoiceContext.MadnessCostChoice>> contextTypes() {
            return Set.of(ChoiceContext.MadnessCostChoice.class);
        }

        @Override
        public void validate(GameData gameData, Player player,
                             ChoiceContext.MadnessCostChoice context, ListAnswer answer) {
            if (refuse) {
                throw new IllegalStateException("Refused");
            }
        }

        @Override
        public Epilogue apply(GameData gameData, Player player,
                              ChoiceContext.MadnessCostChoice context, ListAnswer answer) {
            answers.add(answer);
            awaitingWhenApplied.add(gameData.interaction.isAwaitingInput());
            return epilogue;
        }
    }

    /** Records each chosen id; optionally kills before changing anything, or refuses every answer in validate. */
    private static final class RecordingPermanentContinuation
            implements PermanentChoiceContinuation<PermanentChoiceContext.CipherEncode> {

        private final boolean kills;
        private final List<UUID> answers = new ArrayList<>();
        private boolean refuse;

        private RecordingPermanentContinuation(boolean kills) {
            this.kills = kills;
        }

        @Override
        public Set<Class<? extends PermanentChoiceContext.CipherEncode>> contextTypes() {
            return Set.of(PermanentChoiceContext.CipherEncode.class);
        }

        @Override
        public void validate(GameData gameData, Player player, PermanentChoiceContext.CipherEncode context,
                             UUID answer) {
            if (refuse) {
                throw new IllegalStateException("Refused");
            }
        }

        @Override
        public boolean killsBeforeChangingAnything(PermanentChoiceContext.CipherEncode context, UUID answer) {
            return kills;
        }

        @Override
        public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext.CipherEncode context,
                              UUID answer) {
            answers.add(answer);
            return Epilogue.FINISH;
        }
    }

    @Nested
    @DisplayName("Completing a yes/no question or a card order")
    class CompleteYesNoAndCardOrder {

        private final List<Object> answers = new ArrayList<>();

        private PendingInteraction.YesNoPick question(boolean canPay) {
            registry.register(new YesNoChoiceContinuation<YesNoContext.PayLifeToLookAtMore>() {
                @Override
                public Set<Class<? extends YesNoContext.PayLifeToLookAtMore>> contextTypes() {
                    return Set.of(YesNoContext.PayLifeToLookAtMore.class);
                }

                @Override
                public Epilogue apply(GameData gameData, Player player, YesNoContext.PayLifeToLookAtMore context,
                                      Boolean accepted) {
                    assertThat(gameData.interaction.isAwaitingInput()).isFalse();
                    answers.add(accepted);
                    return Epilogue.FINISH;
                }
            });
            PendingInteraction.YesNoPick question = new PendingInteraction.YesNoPick(alice.getId(),
                    GameText.plain("Pay?"), canPay, new YesNoContext.PayLifeToLookAtMore(List.of()));
            gameData.interaction.beginInteraction(question);
            return question;
        }

        @Test
        @DisplayName("Accepting a payment that can't be made is refused under the same prompt, which can be declined")
        void unpayableAcceptIsRefused() {
            PendingInteraction.YesNoPick question = question(false);
            UUID decision = gameData.interaction.activeDecisionId();

            assertThatThrownBy(() -> registry.completeYesNo(gameData, alice, question, true))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gameData.interaction.activeInteraction()).isSameAs(question);
            assertThat(gameData.interaction.activeDecisionId()).isEqualTo(decision);
            assertThat(answers).isEmpty();

            registry.completeYesNo(gameData, alice, question, false);

            assertThat(answers).containsExactly(false);
            verify(inputCompletionService).end(gameData, Epilogue.FINISH);
        }

        @Test
        @DisplayName("Another player's yes is refused and the same prompt stays awaited")
        void nonDeciderIsRefused() {
            PendingInteraction.YesNoPick question = question(true);

            assertThatThrownBy(() -> registry.completeYesNo(gameData, bob, question, true))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(gameData.interaction.activeInteraction()).isSameAs(question);
        }

        @Test
        @DisplayName("Stored yes/no and card order answers are applied again without a prompt, then ended")
        void storedAnswersAreAppliedAgain() {
            PendingInteraction.YesNoPick question = question(true);
            gameData.interaction.clearAwaitingInput();
            registry.register(new CardOrderContinuation<CardOrderContext.LookedAtLibraryCards>() {
                @Override
                public Set<Class<? extends CardOrderContext.LookedAtLibraryCards>> contextTypes() {
                    return Set.of(CardOrderContext.LookedAtLibraryCards.class);
                }

                @Override
                public Epilogue apply(GameData gameData, Player player,
                                      CardOrderContext.LookedAtLibraryCards context, List<Card> ordered) {
                    answers.add(ordered);
                    return Epilogue.NEXT_PROMPT;
                }
            });
            List<Card> cards = List.of(new Card(), new Card());
            PendingInteraction.LibraryReorder order = PendingInteraction.LibraryReorder.forContext(
                    alice.getId(), cards, true, "Order", new CardOrderContext.LookedAtLibraryCards(true));

            registry.reapply(gameData, new GameData.ContinuationReplay(alice, question, true));
            registry.reapply(gameData, new GameData.ContinuationReplay(alice, order, cards));

            assertThat(answers).containsExactly(true, cards);
            verify(inputCompletionService).end(gameData, Epilogue.FINISH);
            verify(inputCompletionService).end(gameData, Epilogue.NEXT_PROMPT);
        }
    }

    @Nested
    @DisplayName("Completing the choice of a card in a hand")
    class CompleteHandCard {

        private final List<Object> answers = new ArrayList<>();
        private final Card first = new Card();
        private final Card second = new Card();

        private PendingInteraction.HandCardPick pick(boolean canDecline) {
            registry.register(new CardChoiceContinuation<CardChoiceContext.ControlledPlayerPlays>() {
                @Override
                public Set<Class<? extends CardChoiceContext.ControlledPlayerPlays>> contextTypes() {
                    return Set.of(CardChoiceContext.ControlledPlayerPlays.class);
                }

                @Override
                public Epilogue apply(GameData gameData, Player player,
                                      CardChoiceContext.ControlledPlayerPlays context, List<Card> chosen) {
                    assertThat(gameData.interaction.isAwaitingInput()).isFalse();
                    answers.add(chosen.isEmpty() ? "none" : chosen.getFirst());
                    return Epilogue.FINISH;
                }
            });
            gameData.playerHands.put(alice.getId(), new ArrayList<>(List.of(new Card(), new Card())));
            gameData.playerHands.put(bob.getId(), new ArrayList<>(List.of(first, second)));
            PendingInteraction.HandCardPick pick = new PendingInteraction.HandCardPick(alice.getId(), bob.getId(),
                    List.of(1), canDecline, GameText.plain("Choose"),
                    new CardChoiceContext.ControlledPlayerPlays(bob.getId()));
            gameData.interaction.beginInteraction(pick);
            return pick;
        }

        @Test
        @DisplayName("The chosen index names a card of the hand chosen from, which may be another player's")
        void indexNamesACardOfTheHandChosenFrom() {
            registry.completeHandCard(gameData, alice, pick(false), 1);

            assertThat(answers).containsExactly(second);
            verify(inputCompletionService).end(gameData, Epilogue.FINISH);
        }

        @Test
        @DisplayName("A card that isn't offered, declining a mandatory choice and another player's answer are refused")
        void refusedAnswersKeepThePrompt() {
            PendingInteraction.HandCardPick pick = pick(false);
            UUID decision = gameData.interaction.activeDecisionId();

            for (int index : new int[]{0, 2, -1}) {
                assertThatThrownBy(() -> registry.completeHandCard(gameData, alice, pick, index))
                        .isInstanceOf(IllegalStateException.class);
            }
            assertThatThrownBy(() -> registry.completeHandCard(gameData, bob, pick, 1))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(answers).isEmpty();
            assertThat(gameData.interaction.activeInteraction()).isSameAs(pick);
            assertThat(gameData.interaction.activeDecisionId()).isEqualTo(decision);
        }

        @Test
        @DisplayName("An optional choice may be declined, but not answered with a card that isn't offered")
        void optionalChoiceMayBeDeclined() {
            PendingInteraction.HandCardPick pick = pick(true);
            assertThatThrownBy(() -> registry.completeHandCard(gameData, alice, pick, 0))
                    .isInstanceOf(IllegalStateException.class);

            registry.completeHandCard(gameData, alice, pick, -1);

            assertThat(answers).containsExactly("none");
        }

        @Test
        @DisplayName("A stored card is applied again without a prompt, then ended")
        void storedCardIsAppliedAgain() {
            PendingInteraction.HandCardPick pick = pick(false);
            gameData.interaction.clearAwaitingInput();

            registry.reapply(gameData, new GameData.ContinuationReplay(alice, pick, List.of(second)));

            assertThat(answers).containsExactly(second);
            verify(inputCompletionService).end(gameData, Epilogue.FINISH);
        }
    }

    @Nested
    @DisplayName("Completing a choice of offered cards")
    class CompleteCards {

        private final List<Card> offered = List.of(new Card(), new Card(), new Card());
        private final List<UUID> ids = offered.stream().map(Card::getId).toList();
        private final List<List<Card>> answers = new ArrayList<>();
        private boolean available = true;

        private PendingInteraction.CardPick pick(SelectionCount count) {
            registry.register(new CardChoiceContinuation<CardChoiceContext.EnterAsCopy>() {
                @Override
                public Set<Class<? extends CardChoiceContext.EnterAsCopy>> contextTypes() {
                    return Set.of(CardChoiceContext.EnterAsCopy.class);
                }

                @Override
                public void validate(GameData gameData, Player player, CardChoiceContext.EnterAsCopy context,
                                     List<Card> chosen) {
                    if (!available) {
                        throw new IllegalStateException("Gone");
                    }
                }

                @Override
                public Epilogue apply(GameData gameData, Player player, CardChoiceContext.EnterAsCopy context,
                                      List<Card> chosen) {
                    assertThat(gameData.interaction.isAwaitingInput()).isFalse();
                    answers.add(chosen);
                    return Epilogue.FINISH;
                }
            });
            PendingInteraction.CardPick pick = new PendingInteraction.CardPick(alice.getId(), offered, count,
                    GameText.plain("Choose"), new CardChoiceContext.EnterAsCopy());
            gameData.interaction.beginInteraction(pick);
            return pick;
        }

        @Test
        @DisplayName("The chosen cards are given in the order they were chosen")
        void cardsKeepTheirOrder() {
            registry.completeCards(gameData, alice, pick(SelectionCount.atLeast(1, 2)), List.of(ids.get(2), ids.get(0)));

            assertThat(answers).containsExactly(List.of(offered.get(2), offered.get(0)));
            verify(inputCompletionService).end(gameData, Epilogue.FINISH);
        }

        @Test
        @DisplayName("Too few, too many, repeated and unoffered cards, and another player's answer, are refused")
        void refusedAnswersKeepThePrompt() {
            PendingInteraction.CardPick pick = pick(SelectionCount.exactly(2));
            UUID decision = gameData.interaction.activeDecisionId();

            assertThatThrownBy(() -> registry.completeCards(gameData, alice, pick, null))
                    .hasMessage("Must select exactly 2 cards");
            assertThatThrownBy(() -> registry.completeCards(gameData, alice, pick, ids))
                    .hasMessage("Too many cards selected: 3 > 2");
            assertThatThrownBy(() -> registry.completeCards(gameData, alice, pick, List.of(ids.get(0), ids.get(0))))
                    .isInstanceOf(IllegalStateException.class);
            assertThatThrownBy(() -> registry.completeCards(gameData, alice, pick, List.of(ids.get(0), UUID.randomUUID())))
                    .isInstanceOf(IllegalStateException.class);
            assertThatThrownBy(() -> registry.completeCards(gameData, bob, pick, ids.subList(0, 2)))
                    .isInstanceOf(IllegalStateException.class);
            available = false;
            assertThatThrownBy(() -> registry.completeCards(gameData, alice, pick, ids.subList(0, 2)))
                    .hasMessage("Gone");

            assertThat(answers).isEmpty();
            assertThat(gameData.interaction.activeInteraction()).isSameAs(pick);
            assertThat(gameData.interaction.activeDecisionId()).isEqualTo(decision);
        }

        @Test
        @DisplayName("Stored cards are applied again without a prompt, then ended")
        void storedCardsAreAppliedAgain() {
            PendingInteraction.CardPick pick = pick(SelectionCount.exactly(1));
            gameData.interaction.clearAwaitingInput();

            registry.reapply(gameData, new GameData.ContinuationReplay(alice, pick, List.of(offered.get(1))));

            assertThat(answers).containsExactly(List.of(offered.get(1)));
            verify(inputCompletionService).end(gameData, Epilogue.FINISH);
        }
    }

    /** Records each answer to a tap choice. */
    private static final class RecordingMultiContinuation
            implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

        private final List<List<UUID>> answers = new ArrayList<>();

        @Override
        public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
            return Set.of(MultiPermanentChoiceContext.TapPermanentsForAmount.class,
                    MultiPermanentChoiceContext.TapChosenPermanents.class);
        }

        @Override
        public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                              List<UUID> answer) {
            answers.add(answer);
            return Epilogue.FINISH;
        }
    }
}
