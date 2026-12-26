package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.service.input.MayAbilityHandlerService;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.UnlessAnswer;
import com.github.laxika.magicalvibes.service.replacement.HeldMoveService;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import com.github.laxika.magicalvibes.testutil.TestDepartures;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import com.github.laxika.magicalvibes.model.ChoiceContext.ZoneMoveChoice.Subject;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.battlefield.CreaturePositioningSupport;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.MutationSupport;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("List choice continuations")
class ListChoiceContinuationsTest {

    private GameData gameData;
    private Player alice;

    @BeforeEach
    void setUp() {
        alice = new Player(UUID.randomUUID(), "Alice");
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
    }

    private static ListAnswer answer(ChoiceContext context, List<String> keys, String key) {
        return ListAnswer.of(new PendingInteraction.ColorChoice(UUID.randomUUID(), null, null, context, keys,
                "Choose"), key);
    }

    @Nested
    @DisplayName("Chosen mode")
    class ChosenMode {

        private GameLogService gameLogService;
        private ChosenModeContinuation continuation;

        @BeforeEach
        void setUp() {
            gameLogService = mock(GameLogService.class);
            continuation = new ChosenModeContinuation(gameLogService);
        }

        private void assertRecorded(ChoiceContext context, String chosen, Function<GameData, String> recorded) {
            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, List.of(chosen), chosen));

            assertThat(ending).isEqualTo(Epilogue.FINISH);
            assertThat(recorded.apply(gameData)).isEqualTo(chosen);
            ArgumentCaptor<GameLogEntry> entry = ArgumentCaptor.forClass(GameLogEntry.class);
            verify(gameLogService).append(eq(gameData), entry.capture());
            assertThat(entry.getValue().renderFor(null)).isEqualTo("Alice chooses \"" + chosen + "\" for Source.");
        }

        @Test
        @DisplayName("Records a Torment of Hailfire penalty on its progress state and logs it")
        void torment() {
            assertRecorded(new ChoiceContext.TormentPenaltyChoice(alice.getId(), "Source"),
                    ChoiceContext.TormentPenaltyChoice.DISCARD, gd -> gd.torment.chosenMode);
        }

        @Test
        @DisplayName("Records an each-player sacrifice-or-discard pick on its progress state")
        void eachPlayerSacrificeOrDiscard() {
            assertRecorded(new ChoiceContext.EachPlayerSacrificeOrDiscardChoice(alice.getId(), "Source"),
                    ChoiceContext.EachPlayerSacrificeOrDiscardChoice.DISCARD,
                    gd -> gd.eumidianWastewaker.chosenMode);
        }

        @Test
        @DisplayName("Records a villainous choice on its progress state")
        void villainous() {
            assertRecorded(new ChoiceContext.VillainousChoice(alice.getId(), "Source", "Put"),
                    ChoiceContext.VillainousChoice.DRAW, gd -> gd.villainousChoice.chosenMode);
        }

        @Test
        @DisplayName("Records a Forgotten Lore repeat payment on its progress state")
        void forgottenLore() {
            assertRecorded(new ChoiceContext.ForgottenLorePaymentChoice(alice.getId(), "Source", "{G}"),
                    ChoiceContext.ForgottenLorePaymentChoice.DECLINE, gd -> gd.forgottenLore.chosenMode);
        }
    }

    @Nested
    @DisplayName("Ransom choice")
    class RansomChoice {

        private final MayAbilityHandlerService mayAbilityHandlerService = mock(MayAbilityHandlerService.class);
        private final PendingMayAbility discard = question("Discard a card?");
        private final PendingMayAbility pay = question("Pay {2}?");
        private final ChoiceContext.RansomChoice ransom = new ChoiceContext.RansomChoice(List.of(
                new ChoiceContext.RansomChoice.Alternative(0, new DiscardCardTypeCost(null, null), discard),
                new ChoiceContext.RansomChoice.Alternative(1, new PayManaCost("{2}"), pay)));
        private StackEntry entry;

        private PendingMayAbility question(String text) {
            return new PendingMayAbility(new Card(), UUID.randomUUID(), List.of(), GameText.plain(text));
        }

        private Epilogue answered(String key) {
            entry = com.github.laxika.magicalvibes.testutil.TestStackDoor.triggered(new Card(), alice.getId(), "Source", List.of());
            entry.setUnlessAnswer(UnlessAnswer.asking(0, List.of(alice.getId())).offering(List.of(0, 1)));
            gameData.pendingEffectResolutionEntry = entry;
            gameData.pendingEffectResolutionIndex = 0;
            @SuppressWarnings("unchecked")
            ObjectProvider<MayAbilityHandlerService> provider = mock(ObjectProvider.class);
            when(provider.getObject()).thenReturn(mayAbilityHandlerService);
            return new RansomChoiceContinuation(provider).apply(gameData, alice, ransom,
                    answer(ransom, List.of("0", "1", ChoiceContext.RansomChoice.DECLINE), key));
        }

        @Test
        @DisplayName("The way picked is asked about first and its question accepted")
        void picksAWay() {
            assertThat(answered("1")).isEqualTo(Epilogue.NONE);

            assertThat(entry.unlessAnswer(0).alternatives()).containsExactly(1, 0);
            verify(mayAbilityHandlerService).completeResolutionTimeMayChoiceAgain(gameData, alice, true, pay);
        }

        @Test
        @DisplayName("Paying in no way declines")
        void declines() {
            assertThat(answered(ChoiceContext.RansomChoice.DECLINE)).isEqualTo(Epilogue.NONE);

            verify(mayAbilityHandlerService).completeResolutionTimeMayChoiceAgain(gameData, alice, false, discard);
        }

        @Test
        @DisplayName("The answer clears the re-run signal before the payment, which may set it for a pause of its own")
        void clearsTheRerunSignalBeforeThePayment() {
            gameData.rerunCurrentEffectAfterInteraction = true;
            org.mockito.Mockito.doAnswer(invocation -> {
                assertThat(gameData.rerunCurrentEffectAfterInteraction).isFalse();
                gameData.rerunCurrentEffectAfterInteraction = true;
                return null;
            }).when(mayAbilityHandlerService).completeResolutionTimeMayChoiceAgain(gameData, alice, true, pay);

            answered("1");

            assertThat(gameData.rerunCurrentEffectAfterInteraction).isTrue();
        }
    }

    @Nested
    @DisplayName("Mutate order")
    class MutateOrder {

        @Test
        @DisplayName("Refuses the answer once the creature to merge with is gone, and merges on top otherwise")
        void validatesThenMerges() {
            MutationSupport mutationSupport = mock(MutationSupport.class);
            MutateOrderContinuation continuation = new MutateOrderContinuation(mutationSupport);
            var choice = new ChoiceContext.MutateOrderChoice(new StackEntry(StackEntryType.CREATURE_SPELL,
                    new Card(), alice.getId(), "Mutating creature", List.of()));
            ListAnswer top = answer(choice, List.of("TOP", "BOTTOM"), "TOP");

            assertThatThrownBy(() -> continuation.validate(gameData, alice, choice, top))
                    .isInstanceOf(IllegalStateException.class);

            when(mutationSupport.canMerge(gameData, choice.entry())).thenReturn(true);
            continuation.validate(gameData, alice, choice, top);
            assertThat(continuation.apply(gameData, alice, choice, top)).isEqualTo(Epilogue.FINISH);
            verify(mutationSupport).merge(gameData, choice.entry(), true);
        }
    }

    @Nested
    @DisplayName("Turn face-up cost")
    class TurnFaceUpCost {

        private final GameQueryService gameQueryService = mock(GameQueryService.class);
        @SuppressWarnings("unchecked")
        private final ObjectProvider<GameService> gameServiceProvider = mock(ObjectProvider.class);
        private final TurnFaceUpCostContinuation continuation =
                new TurnFaceUpCostContinuation(gameQueryService, gameServiceProvider);
        private final Permanent permanent = mock(Permanent.class);
        private final ChoiceContext.TurnFaceUpCostChoice choice =
                new ChoiceContext.TurnFaceUpCostChoice(UUID.randomUUID());
        private final ListAnswer morph = answer(choice, List.of("Mana cost", "Morph cost"), "Morph cost");

        @BeforeEach
        void putPermanent() {
            when(gameQueryService.findPermanentById(gameData, choice.permanentId())).thenReturn(permanent);
            when(permanent.isFaceDown()).thenReturn(true);
            gameData.playerBattlefields.put(alice.getId(), new ArrayList<>(List.of(permanent)));
        }

        @Test
        @DisplayName("Refuses the answer once the permanent is controlled by someone else")
        void refusesAfterControlChange() {
            gameData.playerBattlefields.put(alice.getId(), new ArrayList<>());

            assertThatThrownBy(() -> continuation.validate(gameData, alice, choice, morph))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Refuses the answer once the permanent can't be turned face up")
        void refusesWhenPrevented() {
            when(gameQueryService.isTurnFaceUpPrevented(gameData, permanent)).thenReturn(true);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, choice, morph))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Turns the permanent face up paying the morph cost when that is the answer")
        void paysMorphCost() {
            GameService gameService = mock(GameService.class);
            when(gameServiceProvider.getObject()).thenReturn(gameService);

            continuation.validate(gameData, alice, choice, morph);
            Epilogue ending = continuation.apply(gameData, alice, choice, morph);

            verify(gameService).completeTurnFaceUpCostChoice(gameData, alice, choice.permanentId(), true);
            assertThat(ending).isEqualTo(Epilogue.FINISH);
        }
    }

    @Nested
    @DisplayName("Death and destruction replacements")
    class DeathReplacements {

        private final DepartureService departureService = mock(DepartureService.class);

        @Test
        @DisplayName("A regeneration shield answer is checked against the shields, recorded, and ends by replaying")
        void regenerationShield() {
            UUID permanentId = UUID.randomUUID();
            var choice = new ChoiceContext.RegenerationShieldChoice(permanentId, Map.of("0", "SHIELD"));
            var continuation = new RegenerationShieldContinuation(departureService);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, choice,
                    answer(choice, List.of("0", "1"), "1")))
                    .isInstanceOf(IllegalArgumentException.class);

            ListAnswer answer = answer(choice, List.of("0"), "0");
            continuation.validate(gameData, alice, choice, answer);
            assertThat(continuation.apply(gameData, alice, choice, answer)).isEqualTo(Epilogue.DEATH_REPLAY_OR_SBA);
            verify(departureService).recordDestructionAnswer(gameData, permanentId, "SHIELD");
        }

        @Test
        @DisplayName("What becomes of a dying permanent goes to its departure batch, or to the stopped removal otherwise")
        void zoneMoveChoice() {
            PermanentRemovalService permanentRemovalService = mock(PermanentRemovalService.class);
            var continuation = new ZoneMoveChoiceContinuation(permanentRemovalService, departureService,
                    mock(HeldMoveService.class));
            MoveOutcome toHand = TestDepartures.outcome(Destination.hand());
            var inBatch = new Subject.OfPermanent(UUID.randomUUID(), true);
            var stopped = new Subject.OfPermanent(UUID.randomUUID(), false);
            for (Subject subject : List.of(inBatch, stopped)) {
                var choice = new ChoiceContext.ZoneMoveChoice(subject, List.of(toHand));
                assertThat(continuation.apply(gameData, alice, choice, answer(choice, List.of("0"), "0")))
                        .isEqualTo(Epilogue.DEATH_REPLAY_OR_SBA);
            }

            verify(departureService).recordOutcome(gameData, inBatch.permanentId(), toHand);
            verify(permanentRemovalService).recordOutcomeForRerun(gameData, stopped.permanentId(), toHand);
            verifyNoMoreInteractions(permanentRemovalService);
        }
    }

    @Nested
    @DisplayName("Entering permanents")
    class Entry {

        private final LibraryChoiceHandlerService libraryChoiceHandlerService =
                mock(LibraryChoiceHandlerService.class);
        private final Permanent permanent = mock(Permanent.class);
        private final BattlefieldEntryRequest request = mock(BattlefieldEntryRequest.class);

        @BeforeEach
        void stubRequest() {
            when(request.permanent()).thenReturn(permanent);
        }

        private final GameQueryService queryService = mock(GameQueryService.class);
        private final BattlefieldEntryService battlefieldEntryService = mock(BattlefieldEntryService.class);

        private EntryReplacementResultContinuation resultContinuation() {
            return new EntryReplacementResultContinuation(libraryChoiceHandlerService, queryService,
                    battlefieldEntryService, mock(GameLogService.class));
        }

        @Test
        @DisplayName("After declining to keep a land untapped, the answer taps it or doesn't and its entry goes on")
        void declinedEntersTapped() {
            Card card = new Card();
            card.setName("Shock Land");
            Permanent land = new Permanent(card);
            PendingMayAbility declined = new PendingMayAbility(card, alice.getId(), List.of(),
                    GameText.plain("Pay 2 life?"), null, null, land.getId());
            when(queryService.findPermanentById(gameData, land.getId())).thenReturn(land);
            var choice = new ChoiceContext.DeclinedEntersTappedChoice(declined);
            List<String> options = List.of("Tapped", "Untapped");

            assertThat(resultContinuation().apply(gameData, alice, choice, answer(choice, options, "Untapped")))
                    .isEqualTo(Epilogue.FINISH);
            assertThat(land.isTapped()).isFalse();
            resultContinuation().apply(gameData, alice, choice, answer(choice, options, "Tapped"));

            assertThat(land.isTapped()).isTrue();
            verify(battlefieldEntryService, org.mockito.Mockito.times(2)).processAnsweredLandEntry(gameData, declined);
        }

        @Test
        @DisplayName("A tapped-entry answer is set on the held permanent and its entry goes on")
        void tappedEntryState() {
            var continuation = resultContinuation();
            var choice = new ChoiceContext.TappedEntryStateChoice(request);

            Epilogue ending = continuation.apply(gameData, alice, choice,
                    answer(choice, List.of("Tapped", "Untapped"), "Tapped"));

            verify(permanent).setChosenTappedEntryState(true);
            verify(libraryChoiceHandlerService).completeTappedEntryStateChoice(gameData, request);
            assertThat(ending).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("An enter-as-a-copy answer picks the source at the answer's position")
        void enterAsCopyOrder() {
            var continuation = resultContinuation();
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();
            var choice = new ChoiceContext.EnterAsCopyOrderChoice(request, List.of(first, second));

            Epilogue ending = continuation.apply(gameData, alice, choice, answer(choice, List.of("A", "B"), "B"));

            verify(permanent).setChosenEnterAsCopySourceId(second);
            verify(libraryChoiceHandlerService).completeTappedEntryStateChoice(gameData, request);
            assertThat(ending).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A position for an entering creature lets its entry go on; one for a creature on the battlefield just goes on")
        void creaturePosition() {
            CreaturePositioningSupport positioning = mock(CreaturePositioningSupport.class);
            var continuation = new CreaturePositionContinuation(positioning, libraryChoiceHandlerService);
            var entering = new ChoiceContext.CreaturePositionChoice(request, UUID.randomUUID(), List.of("0", "1"));
            var moved = new ChoiceContext.CreaturePositionChoice(null, UUID.randomUUID(), List.of("0", "1"));
            when(positioning.completeChoice(gameData, entering, "1")).thenReturn(request);

            assertThat(continuation.apply(gameData, alice, entering, answer(entering, List.of("0", "1"), "1")))
                    .isEqualTo(Epilogue.NONE);
            verify(libraryChoiceHandlerService).completeTappedEntryStateChoice(gameData, request);
            assertThat(continuation.apply(gameData, alice, moved, answer(moved, List.of("0", "1"), "0")))
                    .isEqualTo(Epilogue.FINISH);
        }

        @Test
        @DisplayName("A position answer is checked by the positioning rules before anything is cleared")
        void creaturePositionValidates() {
            CreaturePositioningSupport positioning = mock(CreaturePositioningSupport.class);
            var continuation = new CreaturePositionContinuation(positioning, libraryChoiceHandlerService);
            var moved = new ChoiceContext.CreaturePositionChoice(null, UUID.randomUUID(), List.of("0"));

            continuation.validate(gameData, alice, moved, answer(moved, List.of("0"), "0"));

            verify(positioning).validateChoice(gameData, moved, "0");
            verify(positioning, never()).completeChoice(any(), any(), any());
        }
    }

    @Test
    @DisplayName("A capped counter amount is handed to the parked resolution as its chosen X")
    void cappedCounterAmount() {
        var continuation = new CappedCounterAmountContinuation();
        var choice = new ChoiceContext.CappedCounterAmountChoice(UUID.randomUUID());

        Epilogue ending = continuation.apply(gameData, alice, choice, answer(choice, List.of("0", "1", "2"), "2"));

        assertThat(gameData.chosenXValue).isEqualTo(2);
        assertThat(ending).isEqualTo(Epilogue.FINISH);
    }
}
