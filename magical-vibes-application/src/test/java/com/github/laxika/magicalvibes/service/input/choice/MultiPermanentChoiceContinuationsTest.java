package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.ExileFaceDownPileEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.AttachAnyNumberOfControlledEquipmentToTargetCreatureEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseEquipmentToUnattachEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChoosePermanentsEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseTwoCreaturesByPowerDifferenceEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseUpToThreeNonlandPermanentsThenOpponentChoosesOneEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CreateTokenCopiesOfChosenDistinctControlledTokensEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CreateTokenCopiesOfSaddledCreatureEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.EquipSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileAnyNumberOfPermanentsUntilSourceLeavesEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFaceDownPileEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileForEachLifeLostEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.FlickerEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.InventoryManagementEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.MakeCreatureUnblockableEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.SimultaneousCounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PhaseOutUpToNControlledPermanentsEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ReturnAurasAttachedToDyingCreatureAndAttachEquipmentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ReturnChosenPermanentsToHandEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.TapUntapSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.VotingSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceBattlefieldHandlerService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceHandlerService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceTriggerHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.testutil.TestDepartures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("Multi-permanent choice continuations: tap, untap, bounce, counters, attachments and chosen objects")
class MultiPermanentChoiceContinuationsTest {

    private GameData gameData;
    private Player alice;
    private Player bob;
    private GameQueryService gameQueryService;
    private GameLogService gameLogService;

    @BeforeEach
    void setUp() {
        alice = new Player(UUID.randomUUID(), "Alice");
        bob = new Player(UUID.randomUUID(), "Bob");
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
        gameData.playerIds.add(alice.getId());
        gameData.playerIds.add(bob.getId());
        gameData.playerIdToName.put(alice.getId(), "Alice");
        gameData.playerIdToName.put(bob.getId(), "Bob");
        gameQueryService = mock(GameQueryService.class);
        gameLogService = mock(GameLogService.class);
    }

    private Permanent permanent(String name) {
        Card card = new Card();
        card.setName(name);
        Permanent permanent = new Permanent(card);
        when(gameQueryService.findPermanentById(gameData, permanent.getId())).thenReturn(permanent);
        return permanent;
    }

    private void awaitSomething() {
        gameData.interaction.beginInteraction(new PendingInteraction.ColorChoice(alice.getId(), null, null, null,
                List.of("A"), "Next"));
    }

    @Nested
    @DisplayName("Tapping and untapping the chosen permanents")
    class TapAndUntap {

        private TapUntapSupport tapUntapSupport;
        private TapOrUntapChosenContinuation continuation;

        @BeforeEach
        void setUp() {
            tapUntapSupport = mock(TapUntapSupport.class);
            continuation = new TapOrUntapChosenContinuation(gameQueryService, gameLogService, tapUntapSupport);
        }

        @Test
        @DisplayName("Untapping the one chosen permanent untaps it and checks state-based actions first")
        void untapChosenPermanentUntapsIt() {
            Permanent land = permanent("Forest");

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.UntapChosenPermanent("Initiate's Companion"),
                    List.of(land.getId()));

            verify(tapUntapSupport).untapPermanent(gameData, land);
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("Untapping the one chosen permanent can't be answered with none")
        void untapChosenPermanentNeedsOne() {
            var choice = new PendingInteraction.MultiPermanentChoice(alice.getId(), List.of(UUID.randomUUID()), 1,
                    new MultiPermanentChoiceContext.UntapChosenPermanent("Initiate's Companion"), "Untap");

            assertThatThrownBy(() -> ChoiceContinuationRegistry.requireMultiPermanentShape(choice, List.of()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Must select exactly 1 permanent");
        }

        @Test
        @DisplayName("Tapping any number taps each chosen permanent still on the battlefield")
        void tapAnyNumberTapsEachChosen() {
            Permanent first = permanent("Bear");
            UUID gone = UUID.randomUUID();

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.TapAnyNumberPermanents(), List.of(first.getId(), gone));

            verify(tapUntapSupport).tapPermanent(gameData, first);
            verify(tapUntapSupport, times(1)).tapPermanent(any(), any());
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }
    }

    @Nested
    @DisplayName("Tapping the chosen permanents for a benefit")
    class TapForBenefit {

        private TapUntapSupport tapUntapSupport;
        private DamageSupport damageSupport;
        private MakeCreatureUnblockableEffectHandler unblockableHandler;
        private TapChosenForBenefitContinuation continuation;

        @BeforeEach
        void setUp() {
            tapUntapSupport = mock(TapUntapSupport.class);
            damageSupport = mock(DamageSupport.class);
            unblockableHandler = mock(MakeCreatureUnblockableEffectHandler.class);
            continuation = new TapChosenForBenefitContinuation(gameQueryService, gameLogService, tapUntapSupport,
                    damageSupport, unblockableHandler);
        }

        @Test
        @DisplayName("A creature that became tapped can't be chosen to make the source unblockable")
        void tappedCreatureIsRefused() {
            Permanent bear = permanent("Bear");
            bear.tap();
            when(gameQueryService.isCreature(gameData, bear)).thenReturn(true);
            when(gameQueryService.findPermanentController(gameData, bear.getId())).thenReturn(alice.getId());

            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new MultiPermanentChoiceContext.TapOtherCreaturesForUnblockable(UUID.randomUUID(), 1),
                    List.of(bear.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("no longer an eligible other untapped creature");
        }

        @Test
        @DisplayName("Tapping the required number of other creatures makes the source unblockable")
        void requiredTapMakesSourceUnblockable() {
            Permanent bear = permanent("Bear");
            Permanent source = permanent("Source");
            when(gameQueryService.isCreature(gameData, bear)).thenReturn(true);
            when(tapUntapSupport.tapPermanent(gameData, bear)).thenReturn(true);

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.TapOtherCreaturesForUnblockable(source.getId(), 1),
                    List.of(bear.getId()));

            verify(unblockableHandler).makeUnblockableThisTurn(eq(gameData), eq(source), any(),
                    eq(source.getId()), eq(alice.getId()));
            assertThat(epilogue).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("Myr Battlesphere taps the chosen Myr and deals that much damage to the attacked player")
        void subtypeBoostTapsAndDamagesTheAttackedPlayer() {
            Permanent myr = permanent("Myr");
            StackEntry trigger = new StackEntry(new Card(), alice.getId());
            trigger.setAttackedTargetId(bob.getId());

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.TapSubtypeBoost(UUID.randomUUID(), trigger),
                    List.of(myr.getId()));

            assertThat(myr.isTapped()).isTrue();
            verify(damageSupport).resolveAnyTargetDamage(gameData, trigger, bob.getId(), 1, false);
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("Choosing only already tapped permanents boosts nothing")
        void alreadyTappedChoiceBoostsNothing() {
            Permanent tapped = permanent("Tapped");
            tapped.tap();
            UUID sourceId = UUID.randomUUID();

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.TapAnyNumberBoostSelf(sourceId, 1, 0),
                    List.of(tapped.getId()));

            verify(gameQueryService, never()).findPermanentById(gameData, sourceId);
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }
    }

    @Nested
    @DisplayName("Returning the chosen permanents to hand")
    class Bounce {

        private PermanentRemovalService permanentRemovalService;
        private DepartureService departureService;
        private BounceChosenContinuation continuation;

        @BeforeEach
        void setUp() {
            permanentRemovalService = mock(PermanentRemovalService.class);
            departureService = TestDepartures.moving();
            continuation = new BounceChosenContinuation(gameQueryService, gameLogService, permanentRemovalService,
                    departureService);
        }

        @Test
        @DisplayName("Choosing no targets returns nothing and keeps the priority passes")
        void noTargetsReturnNothing() {
            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.ReturnTargetPermanentsToHand(), List.of());

            verifyNoInteractions(permanentRemovalService);
            assertThat(epilogue).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("The chosen permanents are returned together")
        void chosenPermanentsReturnTogether() {
            Permanent island = permanent("Island");
            Permanent forest = permanent("Forest");

            continuation.apply(gameData, alice, new MultiPermanentChoiceContext.ReturnTargetPermanentsToHand(),
                    List.of(island.getId(), forest.getId()));

            verify(departureService).departNow(eq(gameData),
                    eq(DepartureBatch.moving(List.of(island, forest), Destination.hand())), any());
        }

        @Test
        @DisplayName("A forced return bounces the chosen permanents and checks state-based actions first")
        void forcedReturnBounces() {
            Permanent island = permanent("Island");
            gameData.playerBattlefields.put(alice.getId(), new ArrayList<>(List.of(island)));

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.ForcedReturnToHand(alice.getId()), List.of(island.getId()));

            verify(departureService).departNow(eq(gameData),
                    eq(DepartureBatch.moving(List.of(island), Destination.hand())), any());
            verify(permanentRemovalService).removeOrphanedAuras(gameData);
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }
    }

    @Nested
    @DisplayName("Putting counters on the chosen permanents")
    class Counters {

        private SimultaneousCounterSupport counterSupport;
        private PredicateEvaluationService predicateEvaluationService;
        private ResolutionCostPaymentService resolutionCostPaymentService;
        private PlaceCountersOnChosenContinuation continuation;
        private StackEntry entry;

        @BeforeEach
        void setUp() {
            counterSupport = mock(SimultaneousCounterSupport.class);
            predicateEvaluationService = mock(PredicateEvaluationService.class);
            resolutionCostPaymentService = mock(ResolutionCostPaymentService.class);
            continuation = new PlaceCountersOnChosenContinuation(gameQueryService, counterSupport,
                    predicateEvaluationService, resolutionCostPaymentService);
            entry = new StackEntry(new Card(), alice.getId());
            gameData.pendingEffectResolutionEntry = entry;
        }

        @Test
        @DisplayName("Counters go on the one chosen permanent of the controller's")
        void ownPlacementPutsCounters() {
            Permanent bear = permanent("Bear");

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.OwnPermanentCounterPlacement(CounterType.PLUS_ONE_PLUS_ONE, 2,
                            true), List.of(bear.getId()));

            verify(counterSupport).putOn(gameData, entry, bear, CounterType.PLUS_ONE_PLUS_ONE, 2);
            assertThat(epilogue).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("A mandatory placement can't be answered with none")
        void mandatoryPlacementNeedsOne() {
            var choice = new PendingInteraction.MultiPermanentChoice(alice.getId(), List.of(UUID.randomUUID()), 1,
                    new MultiPermanentChoiceContext.OwnPermanentCounterPlacement(CounterType.PLUS_ONE_PLUS_ONE, 1,
                            true), "Choose");

            assertThatThrownBy(() -> ChoiceContinuationRegistry.requireMultiPermanentShape(choice, List.of()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Must select exactly 1 permanent");
        }

        @Test
        @DisplayName("A placement attributed to the choosing player is put by that player")
        void byPlayerAttributesThePlacement() {
            Permanent bear = permanent("Bear");

            continuation.apply(gameData, alice, new MultiPermanentChoiceContext.OwnPermanentCounterPlacementByPlayer(
                    CounterType.PLUS_ONE_PLUS_ONE, 1, bob.getId(), true), List.of(bear.getId()));

            verify(counterSupport).putOn(gameData, entry, bear, CounterType.PLUS_ONE_PLUS_ONE, 1, bob.getId());
        }

        @Test
        @DisplayName("A placement for a following effect remembers the chosen permanent")
        void chosenReferenceIsRemembered() {
            Permanent bear = permanent("Bear");

            continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.OwnPermanentCounterPlacementWithChosenReference(
                            CounterType.PLUS_ONE_PLUS_ONE, 1, false), List.of(bear.getId()));

            assertThat(entry.getChosenPermanentId()).isEqualTo(bear.getId());
        }

        @Test
        @DisplayName("Only chosen permanents the answering player controls and that match get counters")
        void onChosenPermanentsChecksControlAndFilter() {
            Permanent mine = permanent("Mine");
            Permanent theirs = permanent("Theirs");
            when(gameQueryService.findPermanentController(gameData, mine.getId())).thenReturn(alice.getId());
            when(gameQueryService.findPermanentController(gameData, theirs.getId())).thenReturn(bob.getId());
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gameData), any(Permanent.class), any()))
                    .thenReturn(true);

            continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.OwnPermanentCounterPlacementOnChosenPermanents(
                            CounterType.PLUS_ONE_PLUS_ONE, 1, null), List.of(mine.getId(), theirs.getId()));

            verify(counterSupport).put(gameData, entry, List.of(new ChoiceContext.PlannedCounters(mine.getId(),
                    CounterType.PLUS_ONE_PLUS_ONE, 1, alice.getId())));
        }

        @Test
        @DisplayName("A cumulative-upkeep pick that asks for the next creature ends with that prompt")
        void opponentCreaturePickAskingNextEndsWithIt() {
            var context = new MultiPermanentChoiceContext.OpponentCreatureCounterPlacement(CounterType.AGE, 2,
                    alice.getId());
            when(resolutionCostPaymentService.completeOpponentCreatureCounterPick(eq(gameData), any(), eq(context)))
                    .thenReturn(false);

            assertThat(continuation.apply(gameData, alice, context, List.of(UUID.randomUUID())))
                    .isEqualTo(Epilogue.NONE);
        }
    }

    @Nested
    @DisplayName("Moving the chosen Auras and Equipment")
    class Attachments {

        private InputCompletionService inputCompletionService;
        private PlayerInputService playerInputService;
        private ChooseEquipmentToUnattachEffectHandler unattachHandler;
        private ChoiceContinuationRegistry registry;

        @BeforeEach
        void setUp() {
            inputCompletionService = mock(InputCompletionService.class);
            playerInputService = mock(PlayerInputService.class);
            unattachHandler = mock(ChooseEquipmentToUnattachEffectHandler.class);
            InventoryManagementEffectHandler inventoryManagement = new InventoryManagementEffectHandler(
                    gameQueryService, playerInputService, mock(AuraAttachmentService.class),
                    mock(EquipSupport.class), gameLogService, inputCompletionService);
            registry = new ChoiceContinuationRegistry(() -> inputCompletionService,
                    () -> mock(PermanentChoiceHandlerService.class),
                    () -> mock(PermanentChoiceTriggerHandlerService.class), () -> mock(VotingSupport.class));
            registry.register(new AttachmentChoiceContinuation(
                    mock(AttachAnyNumberOfControlledEquipmentToTargetCreatureEffectHandler.class),
                    inventoryManagement,
                    mock(ReturnAurasAttachedToDyingCreatureAndAttachEquipmentEffectHandler.class), unattachHandler));
        }

        private void answerInventoryManagement(List<UUID> offered, List<UUID> chosen) {
            var choice = new PendingInteraction.MultiPermanentChoice(alice.getId(), offered, offered.size(),
                    new MultiPermanentChoiceContext.InventoryManagementAttachmentSelection(alice.getId()), "Choose");
            gameData.interaction.beginInteraction(choice);
            registry.completeMultiPermanent(gameData, alice, choice, chosen);
        }

        @Test
        @DisplayName("Inventory Management with nothing chosen ends its answer once")
        void inventoryManagementNothingChosenEndsOnce() {
            answerInventoryManagement(List.of(UUID.randomUUID()), List.of());

            verify(inputCompletionService, never()).sbaProcessMayAbilitiesThenAutoPass(any());
            verify(inputCompletionService, times(1)).end(gameData, Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("Inventory Management whose chosen attachments are all gone ends its answer once")
        void inventoryManagementAllGoneEndsOnce() {
            UUID gone = UUID.randomUUID();

            answerInventoryManagement(List.of(gone), List.of(gone));

            verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(),
                    any(com.github.laxika.magicalvibes.model.text.GameText.class));
            verify(inputCompletionService, never()).sbaProcessMayAbilitiesThenAutoPass(any());
            verify(inputCompletionService, times(1)).end(gameData, Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("Unattaching an Equipment keeps the priority passes")
        void unattachKeepsPasses() {
            var context = new MultiPermanentChoiceContext.UnattachEquipmentFromControlledCreature(
                    new StackEntry(new Card(), alice.getId()));
            UUID equipment = UUID.randomUUID();
            var choice = new PendingInteraction.MultiPermanentChoice(alice.getId(), List.of(equipment), 1, context,
                    "Choose");
            gameData.interaction.beginInteraction(choice);

            registry.completeMultiPermanent(gameData, alice, choice, List.of(equipment));

            verify(unattachHandler).completeChoice(gameData, List.of(equipment), context);
            verify(inputCompletionService).end(gameData, Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }
    }

    @Nested
    @DisplayName("The chosen permanents for the parked effect")
    class ParkedEntry {

        private ChoosePermanentsEffectHandler choosePermanentsHandler;
        private ChooseTwoCreaturesByPowerDifferenceEffectHandler chooseTwoHandler;
        private ParkedEntryMultiChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            choosePermanentsHandler = mock(ChoosePermanentsEffectHandler.class);
            chooseTwoHandler = mock(ChooseTwoCreaturesByPowerDifferenceEffectHandler.class);
            continuation = new ParkedEntryMultiChoiceContinuation(gameQueryService, chooseTwoHandler,
                    mock(CreateTokenCopiesOfChosenDistinctControlledTokensEffectHandler.class),
                    mock(ReturnChosenPermanentsToHandEffectHandler.class),
                    mock(PhaseOutUpToNControlledPermanentsEffectHandler.class), choosePermanentsHandler);
        }

        @Test
        @DisplayName("An answer is refused while no effect is parked")
        void refusedWithoutParkedEntry() {
            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new MultiPermanentChoiceContext.ChooseTwoCreaturesByPowerDifference(),
                    List.of(UUID.randomUUID(), UUID.randomUUID())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("No pending effect resolution entry");
        }

        @Test
        @DisplayName("Two tokens with the same name can't both be copied")
        void sameNamedTokensAreRefused() {
            Permanent first = permanent("Soldier");
            Permanent second = permanent("Soldier");
            gameData.pendingEffectResolutionEntry = new StackEntry(new Card(), alice.getId());

            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new MultiPermanentChoiceContext.CreateTokenCopiesOfChosenDistinctControlledTokens(),
                    List.of(first.getId(), second.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Chosen tokens must have different names");
        }

        @Test
        @DisplayName("Two creatures go to the parked effect and the answer checks state-based actions first")
        void chooseTwoGoesToTheParkedEffect() {
            StackEntry entry = new StackEntry(new Card(), alice.getId());
            gameData.pendingEffectResolutionEntry = entry;
            List<UUID> chosen = List.of(UUID.randomUUID(), UUID.randomUUID());

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.ChooseTwoCreaturesByPowerDifference(), chosen);

            verify(chooseTwoHandler).completeChoice(gameData, chosen, entry);
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("Two creatures must be chosen")
        void chooseTwoNeedsTwo() {
            var choice = new PendingInteraction.MultiPermanentChoice(alice.getId(),
                    List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()), 3,
                    new MultiPermanentChoiceContext.ChooseTwoCreaturesByPowerDifference(), "Choose");

            assertThatThrownBy(() -> ChoiceContinuationRegistry.requireMultiPermanentShape(choice,
                    List.of(choice.validIds().getFirst())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Must select exactly 2 permanents");
        }
    }

    @Nested
    @DisplayName("Objects chosen for what an effect does with them")
    class ChosenObjects {

        private ExileFaceDownPileEffectHandler faceDownPileHandler;
        private FlickerEffectHandler flickerHandler;
        private CreateTokenCopiesOfSaddledCreatureEffectHandler saddleHandler;
        private ResolutionCostPaymentService resolutionCostPaymentService;
        private PermanentChoiceBattlefieldHandlerService battlefieldHandler;
        private ChosenObjectsEffectContinuation continuation;

        @BeforeEach
        void setUp() {
            faceDownPileHandler = mock(ExileFaceDownPileEffectHandler.class);
            flickerHandler = mock(FlickerEffectHandler.class);
            saddleHandler = mock(CreateTokenCopiesOfSaddledCreatureEffectHandler.class);
            resolutionCostPaymentService = mock(ResolutionCostPaymentService.class);
            battlefieldHandler = mock(PermanentChoiceBattlefieldHandlerService.class);
            continuation = new ChosenObjectsEffectContinuation(gameQueryService, mock(AmountEvaluationService.class),
                    mock(DamageSupport.class), resolutionCostPaymentService, faceDownPileHandler,
                    mock(ExileAnyNumberOfPermanentsUntilSourceLeavesEffectHandler.class),
                    mock(ExileForEachLifeLostEffectHandler.class), flickerHandler, saddleHandler,
                    mock(ChooseUpToThreeNonlandPermanentsThenOpponentChoosesOneEffectHandler.class),
                    battlefieldHandler);
        }

        @Test
        @DisplayName("A permanent that can no longer go into the face-down pile is refused")
        void faceDownPileRefusesUnchoosable() {
            var context = new MultiPermanentChoiceContext.ExileInFaceDownPile(
                    new StackEntry(new Card(), alice.getId()), mock(ExileFaceDownPileEffect.class));
            List<UUID> chosen = List.of(UUID.randomUUID());
            when(faceDownPileHandler.canChoose(gameData, chosen, context)).thenReturn(false);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, chosen))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("face-down pile");
        }

        @Test
        @DisplayName("A saddled-creature copy that asks the next iteration ends with that prompt")
        void saddleCopyAskingNextEndsWithIt() {
            var context = new MultiPermanentChoiceContext.CreateTokenCopiesOfSaddledCreature(
                    new StackEntry(new Card(), alice.getId()), 2);
            org.mockito.Mockito.doAnswer(invocation -> {
                awaitSomething();
                return null;
            }).when(saddleHandler).completeChoice(eq(gameData), any(), eq(context));

            assertThat(continuation.apply(gameData, alice, context, List.of(UUID.randomUUID())))
                    .isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A flicker whose returning permanent asks a choice ends with that prompt")
        void flickerAskingAnEntryChoiceEndsWithIt() {
            var context = new MultiPermanentChoiceContext.FlickerAnyNumber(new StackEntry(new Card(), alice.getId()),
                    null);
            org.mockito.Mockito.doAnswer(invocation -> {
                awaitSomething();
                return null;
            }).when(flickerHandler).completeAnyNumberChoice(eq(gameData), any(), eq(context));

            assertThat(continuation.apply(gameData, alice, context, List.of())).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A flicker that asks nothing goes on with the resolution, keeping the priority passes")
        void finishedFlickerKeepsPasses() {
            var context = new MultiPermanentChoiceContext.FlickerAnyNumber(new StackEntry(new Card(), alice.getId()),
                    null);

            assertThat(continuation.apply(gameData, alice, context, List.of()))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("A ransom pick paid together is recorded for the payer and checks state-based actions first")
        void ransomPickIsRecorded() {
            List<UUID> chosen = List.of(UUID.randomUUID());

            Epilogue epilogue = continuation.apply(gameData, bob,
                    new MultiPermanentChoiceContext.AnyPlayerPaymentPick(bob.getId()), chosen);

            verify(resolutionCostPaymentService).completePick(gameData, bob.getId(), chosen);
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("A ransom pick must name as many permanents as asked")
        void ransomPickNeedsAll() {
            var choice = new PendingInteraction.MultiPermanentChoice(bob.getId(),
                    List.of(UUID.randomUUID(), UUID.randomUUID()), 2,
                    new MultiPermanentChoiceContext.AnyPlayerPaymentPick(bob.getId()), "Pay");

            assertThatThrownBy(() -> ChoiceContinuationRegistry.requireMultiPermanentShape(choice,
                    List.of(choice.validIds().getFirst())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Must select exactly 2 permanents");
        }

        @Test
        @DisplayName("Players chosen as a permanent enters are checked before anything changes")
        void playersAsEntersAreCheckedFirst() {
            var context = new MultiPermanentChoiceContext.ChoosePlayersAsEnter(null);
            List<UUID> chosen = List.of(bob.getId());
            when(battlefieldHandler.validateChosenPlayersAsEnter(gameData, chosen, null))
                    .thenThrow(new IllegalStateException("Choose two players"));

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, chosen))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Choose two players");
            verify(battlefieldHandler, never()).recordChosenPlayersAsEnter(any(), any(), any());
        }

        @Test
        @DisplayName("Players chosen as a permanent enters end with state-based actions when nothing more is asked")
        void playersAsEntersEndWithSba() {
            List<UUID> chosen = List.of(bob.getId());

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.ChoosePlayersAsEnter(null), chosen);

            verify(battlefieldHandler).recordChosenPlayersAsEnter(gameData, chosen, null);
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }
    }

    @Nested
    @DisplayName("The counts the records declare")
    class Counts {

        @Test
        @DisplayName("Tapping other creatures for unblockability takes exactly the required number or none")
        void tapOtherCreaturesExactlyOrNone() {
            var context = new MultiPermanentChoiceContext.TapOtherCreaturesForUnblockable(UUID.randomUUID(), 2);

            assertThat(context.selectionCount(4).allows(0)).isTrue();
            assertThat(context.selectionCount(4).allows(1)).isFalse();
            assertThat(context.selectionCount(4).allows(2)).isTrue();
        }

        @Test
        @DisplayName("Only the opponent's pick of My Will Is Irresistible must be exactly one")
        void chooseUpToThreeOpponentPicksOne() {
            var controllerPick = new MultiPermanentChoiceContext.ChooseUpToThreeNonlandPermanentsThenOpponentChoosesOne(
                    alice.getId(), bob.getId(), List.of(), "Source", false);
            var opponentPick = new MultiPermanentChoiceContext.ChooseUpToThreeNonlandPermanentsThenOpponentChoosesOne(
                    alice.getId(), bob.getId(), List.of(), "Source", true);

            assertThat(controllerPick.selectionCount(3).allows(0)).isTrue();
            assertThat(opponentPick.selectionCount(3).allows(0)).isFalse();
            assertThat(opponentPick.selectionCount(3).allows(1)).isTrue();
        }

        @Test
        @DisplayName("Returning chosen permanents takes at least the effect's minimum")
        void returnChosenAtLeastMinimum() {
            var context = new MultiPermanentChoiceContext.ReturnChosenPermanentsToHand(null, 2);

            assertThat(context.selectionCount(3).allows(1)).isFalse();
            assertThat(context.selectionCount(3).allows(3)).isTrue();
        }
    }
}
