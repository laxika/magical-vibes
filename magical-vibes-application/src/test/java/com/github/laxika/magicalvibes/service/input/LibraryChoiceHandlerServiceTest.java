package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.ChosenOpponentFollowUp;
import com.github.laxika.magicalvibes.model.CardPileDisposition;
import com.github.laxika.magicalvibes.model.PendingPileSeparation;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.testutil.DelayedPermanentMoves;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.BecomeForetoldEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LibrarySelectionFollowUp;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueLessThanXPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.networking.SessionManager;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.WarpWorldService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.LegendRuleService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.LibraryRevealChoiceInteractionHandler;
import com.github.laxika.magicalvibes.service.interaction.LibraryReorderInteractionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LibraryChoiceHandlerServiceTest {

    @Mock private SessionManager sessionManager;
    @Mock private GameQueryService gameQueryService;
    @Mock private GraveyardService graveyardService;
    @Mock private BattlefieldEntryService battlefieldEntryService;
    @Mock private BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    @Mock private CastingCostService castingCostService;
    @Mock private LegendRuleService legendRuleService;
    @Mock private StateBasedActionService stateBasedActionService;
    @Mock private GameLogService gameLogService;
    @Mock private CardViewFactory cardViewFactory;
    @Mock private InputCompletionService inputCompletionService;
    @Mock private PlayerInputService playerInputService;
    @Mock private EffectResolutionService effectResolutionService;
    @Mock private ExileService exileService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.MemoriesReturningEffectHandler memoriesReturningEffectHandler;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport permanentCounterSupport;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.LibrarySearchSupport librarySearchSupport;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.ChosenOpponentSupport chosenOpponentSupport;

    private LibraryChoiceHandlerService service;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private Player player1;
    private Player player2;

    @BeforeEach
    void setUp() {
        com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry registry =
                new com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry(
                        () -> mock(com.github.laxika.magicalvibes.service.event.GameMutationCoordinator.class));
        registry.register(new com.github.laxika.magicalvibes.service.interaction.LibrarySearchInteractionHandler(
                mock(LibraryChoiceHandlerService.class)));
        service = new LibraryChoiceHandlerService(battlefieldEntryBatchSupport, gameQueryService,
                castingCostService,
                predicateEvaluationService,
                graveyardService, battlefieldEntryService, legendRuleService,
                stateBasedActionService, gameLogService, inputCompletionService,
                playerInputService, effectResolutionService, exileService, registry,
                mock(com.github.laxika.magicalvibes.service.trigger.pipeline.SpellEvents.class), org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.pipeline.AttachmentTriggers.class),
                librarySearchSupport,
                mock(com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport.class),
                mock(com.github.laxika.magicalvibes.service.DrawService.class),
                mock(com.github.laxika.magicalvibes.service.effect.normalfx.AnimationSupport.class),
                memoriesReturningEffectHandler,
                mock(com.github.laxika.magicalvibes.service.effect.AmountEvaluationService.class),
                mock(com.github.laxika.magicalvibes.service.effect.normalfx.BasicLandSearchQueueSupport.class),
                mock(com.github.laxika.magicalvibes.service.effect.normalfx.GuildFeudSupport.class),
                mock(com.github.laxika.magicalvibes.service.effect.normalfx.ReturnCardExiledWithSourceToBattlefieldEffectHandler.class),
                permanentCounterSupport,
                mock(com.github.laxika.magicalvibes.service.effect.normalfx.ManifestService.class),
                mock(com.github.laxika.magicalvibes.service.cast.CastingPermissionService.class),
                chosenOpponentSupport);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "landEquilibriumSupport",
                mock(com.github.laxika.magicalvibes.service.effect.LandEquilibriumSupport.class));
        registry.register(new LibraryRevealChoiceInteractionHandler(service));
        registry.register(new LibraryReorderInteractionHandler(
                gameLogService, mock(WarpWorldService.class), inputCompletionService));
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        player1 = new Player(player1Id, "Player1");
        player2 = new Player(player2Id, "Player2");
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.activePlayerId = player1Id;
        lenient().when(gameQueryService.cardHasSupertype(any(Card.class), eq(CardSupertype.BASIC),
                eq(gd), any(UUID.class))).thenAnswer(invocation ->
                invocation.<Card>getArgument(0).getSupertypes().contains(CardSupertype.BASIC));
        lenient().when(librarySearchSupport.opponentSearchTopCardsLimit(eq(gd), any(UUID.class)))
                .thenReturn(Integer.MAX_VALUE);
    }

    @Test
    void choosingFromLookedAtCardsDoesNotPubliclyNameTheSelection() {
        Card selected = createCard("Private selection", CardType.CREATURE);
        Card remaining = createCard("Private remainder", CardType.LAND);
        gd.interaction.beginInteraction(new PendingInteraction.LibraryRevealChoice(
                player1Id, List.of(selected, remaining), List.of(selected.getId(), remaining.getId()),
                false, true, false, true, false, 0, null, 1, "Choose.",
                false, 1, false).withRevealSelected(false));

        service.handleLibraryRevealChoice(gd, player1, List.of(selected.getId()));

        assertThat(gd.playerHands.get(player1Id)).containsExactly(selected);
        verify(gameLogService, never()).append(eq(gd),
                argThat((com.github.laxika.magicalvibes.model.GameLogEntry entry) ->
                        entry.plainText().contains("Private selection")));
    }

    @Nested
    @DisplayName("A look-and-choose pick that records its CHOOSE step")
    class RecordsChooseStep {

        @Test
        @DisplayName("A recording reveal choice adds the cards it puts into the hand to the parked entry's CHOOSE step")
        void revealChoiceRecordsChosenCards() {
            Card selected = createCard("Selected", CardType.CREATURE);
            Card remaining = createCard("Remaining", CardType.LAND);
            StackEntry parked = TestStackDoor.triggered(createCard("Source", CardType.CREATURE), player1Id, "Look",
                    List.of());
            parked.recordStep(StepKind.CHOOSE, com.github.laxika.magicalvibes.model.StepOutcome.NONE);
            gd.pendingEffectResolutionEntry = parked;
            gd.interaction.beginInteraction(new PendingInteraction.LibraryRevealChoice(
                    player1Id, List.of(selected, remaining), List.of(selected.getId(), remaining.getId()),
                    false, true, false, true, false, 0, null, 1, "Choose.",
                    false, 0, false).recordingChoice());

            service.handleLibraryRevealChoice(gd, player1, List.of(selected.getId()));

            assertThat(parked.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(selected.getId());
            assertThat(parked.getResolutionResults().outcome(StepKind.CHOOSE).movedCards())
                    .extracting(com.github.laxika.magicalvibes.model.MovedCard::zone)
                    .containsExactly(com.github.laxika.magicalvibes.model.Zone.HAND);
        }

        @Test
        @DisplayName("A reveal choice that does not record leaves the CHOOSE step alone")
        void nonRecordingRevealChoiceLeavesChooseStepAlone() {
            Card selected = createCard("Selected", CardType.CREATURE);
            StackEntry parked = TestStackDoor.triggered(createCard("Source", CardType.CREATURE), player1Id, "Look",
                    List.of());
            gd.pendingEffectResolutionEntry = parked;
            gd.interaction.beginInteraction(new PendingInteraction.LibraryRevealChoice(
                    player1Id, List.of(selected), List.of(selected.getId()),
                    false, true, false, true, false, 0, null, 1, "Choose.", false, 0, false));

            service.handleLibraryRevealChoice(gd, player1, List.of(selected.getId()));

            assertThat(parked.getResolutionResults().outcome(StepKind.CHOOSE).amount()).isZero();
        }

        @Test
        @DisplayName("A recording single pick adds the card it puts into the hand to the parked entry's CHOOSE step")
        void singlePickRecordsChosenCard() {
            Card chosen = createCard("Chosen");
            Card rest = createCard("Rest");
            StackEntry parked = TestStackDoor.triggered(createCard("Source", CardType.CREATURE), player1Id, "Look",
                    List.of());
            gd.pendingEffectResolutionEntry = parked;
            gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(
                    LibrarySearchParams.builder(player1Id, List.of(chosen, rest))
                            .sourceCards(new ArrayList<>(List.of(chosen, rest)))
                            .reorderRemainingToTop(true)
                            .shuffleAfterSelection(false)
                            .destination(LibrarySearchDestination.HAND)
                            .recordsChoice(true)
                            .build(),
                    "Choose one", false));

            service.handleLibraryCardChosen(gd, player1, 0);

            assertThat(gd.playerHands.get(player1Id)).containsExactly(chosen);
            assertThat(parked.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(chosen.getId());
        }
    }

    @Test
    @DisplayName("A face-down exile of a looked-at card lets its exiler look at it and records the exile step")
    void faceDownLookedAtExileRecordsExileStep() {
        Card chosen = createCard("Chosen");
        Card rest = createCard("Rest");
        StackEntry parked = TestStackDoor.triggered(createCard("Source", CardType.CREATURE), player1Id, "Look",
                List.of());
        gd.pendingEffectResolutionEntry = parked;
        doAnswer(inv -> {
            gd.addToExile(player1Id, chosen);
            return null;
        }).when(exileService).exileCardFaceDown(gd, player1Id, chosen, null, player1Id);
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(
                LibrarySearchParams.builder(player1Id, List.of(chosen, rest))
                        .sourceCards(new ArrayList<>(List.of(chosen, rest)))
                        .reorderRemainingToBottom(true)
                        .shuffleAfterSelection(false)
                        .destination(LibrarySearchDestination.EXILE_FACE_DOWN)
                        .build(),
                "Choose one", false));

        service.handleLibraryCardChosen(gd, player1, 0);

        verify(exileService).exileCardFaceDown(gd, player1Id, chosen, null, player1Id);
        assertThat(gd.mayLookAtExiledCard(chosen.getId(), player1Id)).isTrue();
        assertThat(parked.getResolutionResults().outcome(StepKind.EXILE).objectIds()).containsExactly(chosen.getId());
    }

    @Nested
    @DisplayName("A face-down exile that may cast an instant with mana value 2 or less")
    class ExileFaceDownAndMayCastInstant {

        @Test
        @DisplayName("A creature card whose modal double-faced back face is such an instant is offered for that face")
        void modalDoubleFacedInstantBackFaceIsOffered() {
            Card card = modalDoubleFaced(face("Creature", CardType.CREATURE, "{1}{R}"),
                    face("Instant", CardType.INSTANT, "{W}{W}"));

            chooseForFaceDownExileAndMayCastInstant(card);

            assertThat(gd.pendingMayAbilities).singleElement().satisfies(offer -> assertThat(offer.effects())
                    .containsExactly(new com.github.laxika.magicalvibes.model.effect
                            .MayCastExiledCardWithoutPayingManaCostOrPutIntoHandEffect(2, Set.of(CardType.INSTANT))));
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("A modal double-faced card with no instant face goes into the hand")
        void modalDoubleFacedCardWithoutInstantFaceGoesToHand() {
            Card card = modalDoubleFaced(face("Creature", CardType.CREATURE, "{B}"),
                    face("Other creature", CardType.CREATURE, "{G}"));

            chooseForFaceDownExileAndMayCastInstant(card);

            assertThat(gd.pendingMayAbilities).isEmpty();
            assertThat(gd.playerHands.get(player1Id)).containsExactly(card);
        }

        @Test
        @DisplayName("A split card goes into the hand when its only half with mana value 2 or less is a sorcery")
        void splitCardWithoutSuchAnInstantHalfGoesToHand() {
            Card card = splitCard();
            Card sorceryHalf = face("Sorcery half", CardType.SORCERY, "{1}{U}");
            Card instantHalf = face("Instant half", CardType.INSTANT, "{3}{U}{B}");
            judgeSplitHalves(card, sorceryHalf, instantHalf);

            chooseForFaceDownExileAndMayCastInstant(card);

            assertThat(gd.pendingMayAbilities).isEmpty();
            assertThat(gd.playerHands.get(player1Id)).containsExactly(card);
        }

        @Test
        @DisplayName("A split card is offered when one half is itself an instant with mana value 2 or less")
        void splitCardWithSuchAnInstantHalfIsOffered() {
            Card card = splitCard();
            Card sorceryHalf = face("Sorcery half", CardType.SORCERY, "{3}{U}");
            Card instantHalf = face("Instant half", CardType.INSTANT, "{U}");
            judgeSplitHalves(card, sorceryHalf, instantHalf);

            chooseForFaceDownExileAndMayCastInstant(card);

            assertThat(gd.pendingMayAbilities).hasSize(1);
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
        }

        private void judgeSplitHalves(Card card, Card... halves) {
            com.github.laxika.magicalvibes.service.effect.normalfx.SplitCardCastSupport splitCardCastSupport =
                    mock(com.github.laxika.magicalvibes.service.effect.normalfx.SplitCardCastSupport.class);
            org.springframework.test.util.ReflectionTestUtils.setField(
                    service, "splitCardCastSupport", splitCardCastSupport);
            when(splitCardCastSupport.modesMatching(eq(gd), eq(card), eq(player1Id), any()))
                    .thenAnswer(invocation -> {
                        java.util.function.Predicate<Card> test = invocation.getArgument(3);
                        return java.util.stream.IntStream.range(0, halves.length)
                                .filter(index -> test.test(halves[index])).boxed().toList();
                    });
        }

        private static Card splitCard() {
            Card card = createCard("Split", CardType.SORCERY);
            card.setAdditionalTypes(Set.of(CardType.INSTANT));
            card.setSplitHalves(List.of(splitHalf("Sorcery half"), splitHalf("Instant half")));
            card.addSpellEffect(new com.github.laxika.magicalvibes.model.effect.ChooseOneEffect(List.of(
                    new com.github.laxika.magicalvibes.model.effect.ChooseOneEffect.ChooseOneOption(
                            "Sorcery half", List.of()),
                    new com.github.laxika.magicalvibes.model.effect.ChooseOneEffect.ChooseOneOption(
                            "Instant half", List.of()))));
            return card;
        }

        private static com.github.laxika.magicalvibes.model.OracleData splitHalf(String name) {
            return new com.github.laxika.magicalvibes.model.OracleData(name, CardType.INSTANT, Set.of(), "{U}", null,
                    List.of(), List.of(), Set.of(), List.of(), "", null, null, Set.of(), null, null, null);
        }

        private static Card face(String name, CardType type, String manaCost) {
            Card card = createCard(name, type);
            card.setManaCost(manaCost);
            return card;
        }

        private static Card modalDoubleFaced(Card front, Card back) {
            front.setBackFaceCard(back);
            front.setModalDoubleFaced(true);
            return front;
        }

        private void chooseForFaceDownExileAndMayCastInstant(Card chosen) {
            doAnswer(inv -> {
                gd.addToExile(player1Id, chosen);
                return null;
            }).when(exileService).exileCardFaceDown(gd, player1Id, chosen, null);
            gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(
                    LibrarySearchParams.builder(player1Id, List.of(chosen))
                            .sourceCards(new ArrayList<>(List.of(chosen)))
                            .reorderRemainingToBottom(true)
                            .shuffleAfterSelection(false)
                            .destination(LibrarySearchDestination.EXILE_FACE_DOWN_AND_MAY_CAST_OR_PUT_INTO_HAND)
                            .filterCardTypes(Set.of(CardType.INSTANT))
                            .mayCastManaValueAtMost(2)
                            .build(),
                    "Choose one", false));

            service.handleLibraryCardChosen(gd, player1, 0);
        }
    }

    @Test
    void simultaneousCloakingUsesFaceDownEntryAndTriggers() {
        Card creature = createCard("Creature", CardType.CREATURE);
        Card land = createCard("Land", CardType.LAND);
        List<Card> cards = List.of(creature, land);
        List<UUID> ids = cards.stream().map(Card::getId).toList();
        gd.interaction.beginInteraction(new PendingInteraction.LibraryRevealChoice(
                player1Id, cards, ids, false, false, false, true, false,
                0, null, 2, "Choose.", false, 2, false, false, false,
                true, false, null, false, true));

        service.handleLibraryRevealChoice(gd, player1, ids);

        verify(battlefieldEntryService, times(2)).putPermanentOntoBattlefield(
                eq(gd), eq(player1Id), argThat(perm -> perm.isCloaked() && perm.isFaceDown()),
                any(Set.class), any(List.class), isNull());
        verify(battlefieldEntryService).processFaceDownCreatureETBTriggers(gd, player1Id, creature);
        verify(battlefieldEntryService).processFaceDownCreatureETBTriggers(gd, player1Id, land);
        verify(battlefieldEntryService, never()).handleCreatureEnteredBattlefield(
                any(), any(), any(), any(), anyBoolean());
    }

    @Test
    @DisplayName("An optional follow-up is a reflexive may ability that reads the entered permanents as its picks")
    void simultaneousSelectionPassesEnteredPermanentsToFollowUp() {
        CardEffect attach = new DrawCardEffect(1);
        var stackDoor = mock(com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService.class);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "triggeredAbilityStackService", stackDoor);
        Card equipment = createCard("Equipment", CardType.ARTIFACT);
        List<UUID> ids = List.of(equipment.getId());
        gd.pendingEffectResolutionEntry = TestStackDoor.triggered(createCard("Source", CardType.CREATURE), player1Id, "Search", List.of());
        gd.interaction.beginInteraction(new PendingInteraction.LibraryRevealChoice(
                player1Id, List.of(equipment), ids, false, false, false, true, false,
                0, null, 1, "Choose.", false, 0, false, false, false,
                false, false, LibrarySelectionFollowUp.reflexive(attach, "Attach one of them?"), false, true));

        service.handleLibraryRevealChoice(gd, player1, ids);

        ArgumentCaptor<Permanent> entered = ArgumentCaptor.forClass(Permanent.class);
        verify(battlefieldEntryService).putPermanentOntoBattlefield(
                eq(gd), eq(player1Id), entered.capture(), any(Set.class), any(List.class), isNull());
        // The optional follow-up is a reflexive ability, handed to the stack door with the entered permanents.
        ArgumentCaptor<StackEntry> followUp = ArgumentCaptor.forClass(StackEntry.class);
        verify(stackDoor).putMade(eq(gd), followUp.capture());
        assertThat(followUp.getValue().getEffectsToResolve()).containsExactly(new MayEffect(
                attach, "Attach one of them?"));
        assertThat(followUp.getValue().getResolutionResults().pickedIds())
                .containsExactly(entered.getValue().getId());
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static Card createCard(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private static Card createCard(String name, CardType type) {
        Card card = createCard(name);
        card.setType(type);
        return card;
    }

    @Test
    @DisplayName("A finished Threats Undetected search hands the revealed cards to the controller's opponent choice")
    void threatsUndetectedSearchAsksForTheOpponentAfterTheReveal() {
        Card chosen = createCard("Revealed creature", CardType.CREATURE);
        gd.playerDecks.get(player1Id).add(chosen);
        gd.queueInteraction(new PendingPileSeparation(player1Id, null, List.of(), Map.of(),
                List.of(), List.of(), CardPileDisposition.THREATS_UNDETECTED));
        LibrarySearchParams params = LibrarySearchParams.builder(player1Id, List.of(chosen))
                .remainingCount(1)
                .reveals(true)
                .canFailToFind(true)
                .destination(LibrarySearchDestination.THREATS_UNDETECTED_POOL)
                .build();
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(params, "Choose a card", true));

        service.handleLibraryCardChosen(gd, player1, 0);

        verify(chosenOpponentSupport).chooseThen(gd, player1Id, "Threats Undetected",
                new ChosenOpponentFollowUp.ThreatsUndetectedReveal(player1Id, List.of(chosen)));
        assertThat(gd.playerDecks.get(player1Id)).doesNotContain(chosen);
    }

    @Test
    void playableCardFromOpponentsLibraryKeepsOwnerAndSearcherVisibility() {
        Card chosen = createCard("Chosen card", CardType.SORCERY);
        gd.playerDecks.get(player2Id).add(chosen);
        LibrarySearchParams params = LibrarySearchParams.builder(player1Id, List.of(chosen))
                .targetPlayerId(player2Id)
                .destination(LibrarySearchDestination.EXILE_PLAYABLE)
                .build();
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(params, "Choose a card", true));

        service.handleLibraryCardChosen(gd, player1, 0);

        verify(exileService).exileCardFaceDown(gd, player2Id, chosen, null, player1Id);
        assertThat(gd.exilePlayPermissionHolders()).containsEntry(chosen.getId(), player1Id);
        assertThat(gd.playerDecks.get(player2Id)).doesNotContain(chosen);
    }

    @Test
    void playableUntilNextUpkeepCardIsExiledFaceUpUnderItsOwner() {
        Card chosen = createCard("Chosen card", CardType.SORCERY);
        gd.playerDecks.get(player2Id).add(chosen);
        LibrarySearchParams params = LibrarySearchParams.builder(player1Id, List.of(chosen))
                .targetPlayerId(player2Id)
                .destination(LibrarySearchDestination.EXILE_PLAYABLE_UNTIL_NEXT_UPKEEP)
                .build();
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(params, "Choose a card", true));

        service.handleLibraryCardChosen(gd, player1, 0);

        verify(exileService).exileCard(gd, player2Id, chosen);
        assertThat(gd.exilePlayPermissionHolders()).containsEntry(chosen.getId(), player1Id);
    }

    @Test
    @DisplayName("Puts the requested counter on a card entering from a library")
    void putsCounterOnLibraryCardEnteringBattlefield() {
        Card forest = createBasicLand("Forest");
        gd.playerDecks.get(player1Id).add(forest);
        LibrarySearchParams params = LibrarySearchParams.builder(player1Id, List.of(forest))
                .canFailToFind(true)
                .destination(LibrarySearchDestination.BATTLEFIELD_TAPPED)
                .battlefieldCounter(CounterType.STUN)
                .build();
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(params, "Choose a land", true));

        service.handleLibraryCardChosen(gd, player1, 0);

        verify(permanentCounterSupport).placeCounterOnPermanent(
                eq(gd), isNull(), any(), eq(CounterType.STUN), eq(1));
    }

    @Test
    @DisplayName("A subtype-to-battlefield pick leaves the chosen card in the library while picks remain")
    void subtypeToBattlefieldPickDefersEntryWhilePicksRemain() {
        Card plains = createBasicLand("Plains");
        gd.playerDecks.get(player1Id).add(plains);
        when(librarySearchSupport.startNextSubtypeToBattlefieldPick(eq(gd), eq(player1Id), any())).thenReturn(true);
        beginSubtypeToBattlefieldPick(plains, List.of());

        service.handleLibraryCardChosen(gd, player1, 0);

        verify(librarySearchSupport).startNextSubtypeToBattlefieldPick(eq(gd), eq(player1Id),
                argThat(followUp -> followUp.subtypeToBattlefieldPicks().selectedCards().equals(List.of(plains))));
        verifyNoInteractions(battlefieldEntryBatchSupport);
        assertThat(gd.playerDecks.get(player1Id)).containsExactly(plains);
    }

    @Test
    @DisplayName("The last subtype-to-battlefield pick puts every chosen card onto the battlefield together")
    void lastSubtypeToBattlefieldPickEntersAllSelectedCardsTogether() {
        Card plains = createBasicLand("Plains");
        Card forest = createBasicLand("Forest");
        gd.playerDecks.get(player1Id).addAll(List.of(plains, forest));
        beginSubtypeToBattlefieldPick(forest, List.of(plains));

        service.handleLibraryCardChosen(gd, player1, 0);

        verify(battlefieldEntryBatchSupport).begin(eq(gd),
                argThat((List<com.github.laxika.magicalvibes.model.BattlefieldEntryCard> entering) ->
                        entering.stream().map(com.github.laxika.magicalvibes.model.BattlefieldEntryCard::card)
                                .toList().equals(List.of(plains, forest))
                                && entering.stream().noneMatch(
                                        com.github.laxika.magicalvibes.model.BattlefieldEntryCard::tapped)),
                eq(List.of(new com.github.laxika.magicalvibes.model.BattlefieldEntryLibraryRemainder(
                        player1Id, List.of(), true))));
    }

    @Test
    @DisplayName("A subtype-to-battlefield pick records its card as found by the search")
    void subtypeToBattlefieldPickRecordsFoundCard() {
        Card plains = createBasicLand("Plains");
        gd.playerDecks.get(player1Id).add(plains);
        StackEntry searching = parkSearchingEntry();
        when(librarySearchSupport.startNextSubtypeToBattlefieldPick(eq(gd), eq(player1Id), any())).thenReturn(true);
        beginSubtypeToBattlefieldPick(plains, List.of());

        service.handleLibraryCardChosen(gd, player1, 0);

        assertThat(searching.getResolutionResults().outcome(StepKind.SEARCH).objectIds())
                .containsExactly(plains.getId());
    }

    @Test
    @DisplayName("A colour pick into the graveyard records its card as found, going to the graveyard")
    void colourPickToGraveyardRecordsFoundCardAndZone() {
        Card plains = createBasicLand("Plains");
        gd.playerDecks.get(player1Id).add(plains);
        StackEntry searching = parkSearchingEntry();
        var queue = new LibrarySearchFollowUp.SubtypeToBattlefieldPickQueue(List.of(), null,
                LibrarySearchDestination.GRAVEYARD, Set.of(plains.getId()), List.of(), List.of());
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(
                LibrarySearchParams.builder(player1Id, List.of(plains))
                        .canFailToFind(true)
                        .destination(LibrarySearchDestination.GRAVEYARD)
                        .shuffleAfterSelection(false)
                        .followUp(LibrarySearchFollowUp.NONE.withSubtypeToBattlefieldPicks(queue))
                        .build(), "Choose a white card", true));

        service.handleLibraryCardChosen(gd, player1, 0);

        var found = searching.getResolutionResults().outcome(StepKind.SEARCH);
        assertThat(found.objectIds()).containsExactly(plains.getId());
        assertThat(found.movedCards()).extracting(com.github.laxika.magicalvibes.model.MovedCard::zone)
                .containsExactly(com.github.laxika.magicalvibes.model.Zone.GRAVEYARD);
    }

    @Test
    @DisplayName("A pick of the search for up to two basic lands before a d20 roll records its card as found")
    void d20BasicLandPickRecordsFoundCard() {
        Card forest = createBasicLand("Forest");
        gd.playerDecks.get(player1Id).add(forest);
        StackEntry searching = parkSearchingEntry();
        var placement = new com.github.laxika.magicalvibes.model.effect.D20BasicLandPlacementEffect(
                com.github.laxika.magicalvibes.model.effect.D20BasicLandPlacementEffect.Placement.TO_HAND);
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(
                LibrarySearchParams.builder(player1Id, List.of(forest))
                        .remainingCount(1)
                        .reveals(true)
                        .canFailToFind(true)
                        .destination(LibrarySearchDestination.GIFTS_UNGIVEN_POOL)
                        .followUp(LibrarySearchFollowUp.forD20BasicLandSearch(placement, placement, placement))
                        .build(), "Search for up to two basic lands", true));

        service.handleLibraryCardChosen(gd, player1, 0);

        assertThat(searching.getResolutionResults().outcome(StepKind.SEARCH).objectIds())
                .containsExactly(forest.getId());
    }

    private StackEntry parkSearchingEntry() {
        StackEntry searching = TestStackDoor.triggered(createCard("Source", CardType.CREATURE), player1Id,
                "Search", List.of());
        gd.pendingEffectResolutionEntry = searching;
        return searching;
    }

    private void beginSubtypeToBattlefieldPick(Card offered, List<Card> alreadySelected) {
        var queue = new LibrarySearchFollowUp.SubtypeToBattlefieldPickQueue(List.of(), CardType.LAND,
                LibrarySearchDestination.BATTLEFIELD, Set.of(offered.getId()), alreadySelected);
        LibrarySearchParams params = LibrarySearchParams.builder(player1Id, List.of(offered))
                .canFailToFind(true)
                .destination(LibrarySearchDestination.BATTLEFIELD)
                .shuffleAfterSelection(false)
                .followUp(LibrarySearchFollowUp.NONE.withSubtypeToBattlefieldPicks(queue))
                .build();
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(params, "Choose a land", true));
    }

    @Test
    @DisplayName("Adds a persistent controller end-step return trigger to the found creature")
    void addsPersistentControllerEndStepReturnTrigger() {
        Card creature = createCard("Creature", CardType.CREATURE);
        gd.playerDecks.get(player1Id).add(creature);
        LibrarySearchParams params = LibrarySearchParams.builder(player1Id, List.of(creature))
                .canFailToFind(true)
                .sourceCards(new ArrayList<>(List.of(creature)))
                .reorderRemainingToBottom(true)
                .shuffleAfterSelection(false)
                .destination(LibrarySearchDestination.BATTLEFIELD)
                .returnToHandAtEndStep(true)
                .returnToHandAtControllerEndStepId(player1Id)
                .build();
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(
                params, "Choose a creature", true));

        service.handleLibraryCardChosen(gd, player1, 0);

        ArgumentCaptor<Permanent> entered = ArgumentCaptor.forClass(Permanent.class);
        verify(battlefieldEntryService).putPermanentOntoBattlefield(eq(gd), eq(player1Id),
                entered.capture(), any(Set.class), any(List.class), isNull());
        assertThat(PermanentGrants.grantedTriggerEffects(gd, entered.getValue(), Triggers.endStep(ActivePlayer.YOU)))
                .singleElement().isInstanceOf(ReturnToHandEffect.class);
        assertThat(DelayedPermanentMoves.waiting(gd)).isEmpty();
    }

    @Test
    @DisplayName("Face-down exile search puts the unchosen cards into the target player's graveyard")
    void faceDownExileSearchPutsRestIntoTargetGraveyard() {
        Card first = createCard("First");
        Card chosen = createCard("Chosen");
        Card third = createCard("Third");
        List<Card> sourceCards = new ArrayList<>(List.of(first, chosen, third));
        UUID sourcePermanentId = UUID.randomUUID();
        LibrarySearchParams params = LibrarySearchParams.builder(player1Id, List.of(first, chosen, third))
                .canFailToFind(false)
                .targetPlayerId(player2Id)
                .sourceCards(sourceCards)
                .restToGraveyard(true)
                .destination(LibrarySearchDestination.EXILE_ONE_FACE_DOWN_REST_TO_GRAVEYARD)
                .sourcePermanentId(sourcePermanentId)
                .build();
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(params, "Choose one", false));

        service.handleLibraryCardChosen(gd, player1, 1);

        verify(exileService).exileCardFaceDown(gd, player2Id, chosen, sourcePermanentId, player1Id);
        verify(graveyardService).addCardsFromLibraryToGraveyard(gd, player2Id, List.of(first, third));
        assertThat(gd.exilePlayPermissionHolders()).containsEntry(chosen.getId(), player1Id);
        verify(inputCompletionService).processMayAbilitiesThenAutoPassPreservingPriority(gd);
    }

    @Test
    @DisplayName("Bounded face-down exile search takes two cards before bottoming the rest")
    void boundedFaceDownExileSearchTakesTwoCards() {
        Card first = createCard("First");
        Card second = createCard("Second");
        Card third = createCard("Third");
        List<Card> sourceCards = new ArrayList<>(List.of(first, second, third));
        UUID sourcePermanentId = UUID.randomUUID();
        LibrarySearchParams params = LibrarySearchParams.builder(player1Id, new ArrayList<>(sourceCards))
                .canFailToFind(false)
                .targetPlayerId(player2Id)
                .remainingCount(2)
                .sourceCards(sourceCards)
                .reorderRemainingToBottom(true)
                .shuffleAfterSelection(false)
                .destination(LibrarySearchDestination.EXILE_TWO_FACE_DOWN_REST_TO_BOTTOM_RANDOM)
                .sourcePermanentId(sourcePermanentId)
                .build();
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(params, "Choose two", false));

        service.handleLibraryCardChosen(gd, player1, 0);

        PendingInteraction.LibrarySearch next =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(next.params().cards()).containsExactly(second, third);
        assertThat(next.params().remainingCount()).isEqualTo(1);

        service.handleLibraryCardChosen(gd, player1, 0);

        verify(exileService).exileCardFaceDown(gd, player2Id, first, sourcePermanentId, player1Id);
        verify(exileService).exileCardFaceDown(gd, player2Id, second, sourcePermanentId, player1Id);
        assertThat(gd.playerDecks.get(player2Id)).containsExactly(third);
    }

    @Test
    @DisplayName("Bounded top-of-library search takes two cards before graveyarding the rest")
    void boundedTopOfLibrarySearchTakesTwoCards() {
        Card first = createCard("First");
        Card second = createCard("Second");
        Card third = createCard("Third");
        List<Card> sourceCards = new ArrayList<>(List.of(first, second, third));
        LibrarySearchParams params = LibrarySearchParams.builder(player1Id, new ArrayList<>(sourceCards))
                .canFailToFind(true)
                .remainingCount(2)
                .sourceCards(sourceCards)
                .restToGraveyard(true)
                .shuffleAfterSelection(false)
                .destination(LibrarySearchDestination.TOP_OF_LIBRARY)
                .build();
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(params, "Choose up to two", true));

        service.handleLibraryCardChosen(gd, player1, 0);

        PendingInteraction.LibrarySearch next =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(next.params().cards()).containsExactly(second, third);
        assertThat(next.params().remainingCount()).isEqualTo(1);
        assertThat(gd.playerDecks.get(player1Id)).containsExactly(first);

        service.handleLibraryCardChosen(gd, player1, 0);

        assertThat(gd.playerDecks.get(player1Id)).containsExactly(second, first);
        verify(graveyardService).addCardsFromLibraryToGraveyard(gd, player1Id, List.of(third));
        verify(inputCompletionService).processMayAbilitiesThenAutoPassPreservingPriority(gd);
    }

    @Test
    @DisplayName("Face-down exile search can leave casting permission to a source static effect")
    void faceDownExileSearchCanSkipSeparateCastPermission() {
        Card first = createCard("First");
        Card chosen = createCard("Chosen");
        Card third = createCard("Third");
        UUID sourcePermanentId = UUID.randomUUID();
        LibrarySearchParams params = LibrarySearchParams.builder(player1Id, List.of(first, chosen, third))
                .canFailToFind(false)
                .sourceCards(new ArrayList<>(List.of(first, chosen, third)))
                .reorderRemainingToBottom(true)
                .destination(LibrarySearchDestination.EXILE_ONE_FACE_DOWN_REST_TO_BOTTOM_RANDOM)
                .sourcePermanentId(sourcePermanentId)
                .grantExilePlayPermission(false)
                .allowAnyManaType(false)
                .build();
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(params, "Choose one", false));

        service.handleLibraryCardChosen(gd, player1, 1);

        verify(exileService).exileCardFaceDown(gd, player1Id, chosen, sourcePermanentId, player1Id);
        assertThat(gd.exilePlayPermissionHolders()).doesNotContainKey(chosen.getId());
        assertThat(gd.exilePlayAnyManaTypeCardIds()).doesNotContain(chosen.getId());
        verify(inputCompletionService).processMayAbilitiesThenAutoPassPreservingPriority(gd);
    }

    private static Card createBasicLand(String name) {
        Card card = createCard(name, CardType.LAND);
        card.setSupertypes(Set.of(CardSupertype.BASIC));
        return card;
    }

    private void stubCardViewFactory() {
        lenient().when(cardViewFactory.create(any(Card.class))).thenReturn(mock(CardView.class));
    }

    /** Simulates the batched entry moving each entering card out of the library it was revealed from. */
    private void stubBatchEntryLeavesLibrary() {
        doAnswer(invocation -> {
            List<com.github.laxika.magicalvibes.model.BattlefieldEntryCard> entering = invocation.getArgument(1);
            entering.forEach(entry -> gd.playerDecks.get(entry.zoneOwnerId()).remove(entry.card()));
            return null;
        }).when(battlefieldEntryBatchSupport).begin(eq(gd), anyList());
    }

    private void verifyBatchEntered(Card... cards) {
        verify(battlefieldEntryBatchSupport).begin(eq(gd),
                argThat((List<com.github.laxika.magicalvibes.model.BattlefieldEntryCard> entering) ->
                        entering.stream().map(com.github.laxika.magicalvibes.model.BattlefieldEntryCard::card)
                                .toList().equals(List.of(cards))));
    }

    /**
     * Sets up a library search interaction for a player searching for a basic land
     * to put onto the battlefield (the state left by Field of Ruin's resolution).
     */
    private void beginBasicLandBattlefieldSearch(UUID playerId, List<Card> searchCards) {
        beginBasicLandBattlefieldSearch(playerId, searchCards, LibrarySearchFollowUp.NONE);
    }

    private void beginBasicLandBattlefieldSearch(UUID playerId, List<Card> searchCards, LibrarySearchFollowUp followUp) {
        LibrarySearchParams params = LibrarySearchParams.builder(playerId, searchCards)
                .reveals(false)
                .canFailToFind(true)
                .destination(LibrarySearchDestination.BATTLEFIELD)
                .followUp(followUp)
                .build();
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(params, "Search your library for a basic land card and put it onto the battlefield.", true));
    }

    @Nested
    @DisplayName("handleLibraryCardChosen with no follow-up queue")
    class HandleLibraryCardChosenWithoutQueue {

        @Test
        @DisplayName("After last player in queue completes, resolves auto-pass")
        void lastPlayerCompletesResolvesAutoPass() {
            // Player2 is searching; follow-up remainder is empty
            Card forest = createBasicLand("Forest");
            gd.playerDecks.get(player2Id).add(forest);
            beginBasicLandBattlefieldSearch(player2Id, List.of(forest));

            service.handleLibraryCardChosen(gd, player2, 0);

            // Should resolve auto-pass since no searcher remains
            verify(inputCompletionService).processMayAbilitiesThenAutoPassPreservingPriority(gd);
        }

        @Test
        @DisplayName("Queue is not processed when it is empty")
        void emptyQueueDoesNothing() {
            // Player1 searches with no follow-up remainder
            Card plains = createBasicLand("Plains");
            gd.playerDecks.get(player1Id).add(plains);
            beginBasicLandBattlefieldSearch(player1Id, List.of(plains));


            service.handleLibraryCardChosen(gd, player1, 0);

            // No further library search, just auto-pass
            verify(inputCompletionService).processMayAbilitiesThenAutoPassPreservingPriority(gd);
        }

    }

    // =========================================================================
    // handleLibraryCardChosen — resumes trailing spell effects (Exploding Borders)
    // =========================================================================

    @Nested
    @DisplayName("handleLibraryCardChosen resumes remaining effects on the paused spell")
    class ResumesTrailingSpellEffects {

        /** A paused spell whose search (index 0) has a trailing effect left at index 1. */
        private StackEntry pausedEntryWithTrailingEffect() {
            List<CardEffect> effects = List.of(new DrawCardEffect(1), new DrawCardEffect(1));
            return new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Exploding Borders"),
                    player1Id, "Exploding Borders", effects);
        }

        @Test
        @DisplayName("Successful pick resumes the paused stack entry's remaining effects, then auto-passes")
        void successfulPickResumesRemainingEffects() {
            stubCardViewFactory();
            Card plains = createBasicLand("Plains");
            gd.playerDecks.get(player1Id).add(plains);
            beginBasicLandBattlefieldSearch(player1Id, List.of(plains));

            StackEntry paused = pausedEntryWithTrailingEffect();
            gd.pendingEffectResolutionEntry = paused;
            gd.pendingEffectResolutionIndex = 1;

            service.handleLibraryCardChosen(gd, player1, 0);

            verify(effectResolutionService).resolveEffectsFrom(gd, paused, 1);
            verify(inputCompletionService).processMayAbilitiesThenAutoPassPreservingPriority(gd);
        }

        @Test
        @DisplayName("Fail-to-find still resumes the paused stack entry's remaining effects")
        void failToFindResumesRemainingEffects() {
            stubCardViewFactory();
            Card plains = createBasicLand("Plains");
            gd.playerDecks.get(player1Id).add(plains);
            beginBasicLandBattlefieldSearch(player1Id, List.of(plains));

            StackEntry paused = pausedEntryWithTrailingEffect();
            gd.pendingEffectResolutionEntry = paused;
            gd.pendingEffectResolutionIndex = 1;

            service.handleLibraryCardChosen(gd, player1, -1);

            verify(effectResolutionService).resolveEffectsFrom(gd, paused, 1);
            verify(inputCompletionService).processMayAbilitiesThenAutoPassPreservingPriority(gd);
        }

        @Test
        @DisplayName("Search-only spell (no pending entry) does not attempt a resume")
        void noPendingEntryDoesNotResume() {
            stubCardViewFactory();
            Card plains = createBasicLand("Plains");
            gd.playerDecks.get(player1Id).add(plains);
            beginBasicLandBattlefieldSearch(player1Id, List.of(plains));

            service.handleLibraryCardChosen(gd, player1, 0);

            verify(effectResolutionService, never()).resolveEffectsFrom(any(), any(), anyInt());
            verify(inputCompletionService).processMayAbilitiesThenAutoPassPreservingPriority(gd);
        }

        @Test
        @DisplayName("Passes the paused entry's X value to a selected-card follow-up predicate")
        void selectedCardFollowUpReceivesPausedEntryXValue() {
            Card found = createCard("Found");
            CardEffect followUpEffect = new DrawCardEffect(1);
            gd.playerDecks.get(player1Id).add(found);
            gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(
                    LibrarySearchParams.builder(player1Id, List.of(found))
                            .canFailToFind(true)
                            .destination(LibrarySearchDestination.HAND)
                            .followUp(LibrarySearchFollowUp.forSelectedCard(
                                    new CardManaValueLessThanXPredicate(), followUpEffect))
                            .build(),
                    "Choose a card", true));

            StackEntry paused = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Source"),
                    player1Id, "Source", List.of(), 3);
            gd.pendingEffectResolutionEntry = paused;
            gd.pendingEffectResolutionIndex = 0;
            when(predicateEvaluationService.matchesCardPredicate(eq(found),
                    any(CardManaValueLessThanXPredicate.class), isNull(), eq(gd), eq(player1Id),
                    isNull(), isNull(), eq(3))).thenReturn(true);

            service.handleLibraryCardChosen(gd, player1, 0);

            verify(predicateEvaluationService, atLeastOnce()).matchesCardPredicate(eq(found),
                    any(CardManaValueLessThanXPredicate.class), isNull(), eq(gd), eq(player1Id),
                    isNull(), isNull(), eq(3));
            assertThat(paused.getEffectsToResolve()).containsExactly(followUpEffect);
        }

        @Test
        void selectedCardFollowUpIsInsertedUnchangedWithTheChosenCardOnTheEntry() {
            Card found = createCard("Found", CardType.CREATURE);
            gd.playerDecks.get(player1Id).add(found);
            gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(
                    LibrarySearchParams.builder(player1Id, List.of(found))
                            .canFailToFind(true)
                            .destination(LibrarySearchDestination.HAND)
                            .followUp(LibrarySearchFollowUp.forSelectedCard(new CardTypePredicate(CardType.CREATURE),
                                    new BecomeForetoldEffect(Subjects.cardsThisWay(StepKind.EXILE), 2)))
                            .build(), "Choose a card", true));
            StackEntry paused = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Source"),
                    player1Id, "Source", List.of());
            gd.pendingEffectResolutionEntry = paused;
            gd.pendingEffectResolutionIndex = 0;
            when(predicateEvaluationService.matchesCardPredicate(eq(found),
                    any(CardTypePredicate.class), isNull(), eq(gd), eq(player1Id),
                    isNull(), isNull(), eq(0))).thenReturn(true);

            service.handleLibraryCardChosen(gd, player1, 0);

            assertThat(gd.playerHands.get(player1Id)).containsExactly(found);
            assertThat(paused.getEffectsToResolve())
                    .containsExactly(new BecomeForetoldEffect(Subjects.cardsThisWay(StepKind.EXILE), 2));
            assertThat(paused.getChosenObjectCard()).isSameAs(found);
        }
    }

    // =========================================================================
    // handleLibraryRevealChoice — randomRemainingToBottom
    // =========================================================================

    @Nested
    @DisplayName("handleLibraryRevealChoice with randomRemainingToBottom")
    class HandleLibraryRevealChoiceRandomBottom {

        @Test
        @DisplayName("Selected cards go to battlefield, rest go to bottom of library (not graveyard)")
        void selectedToBattlefieldRestToBottom() {
            Card dino = createCard("Colossal Dreadmaw", CardType.CREATURE);
            Card land = createCard("Forest", CardType.LAND);
            Card instant = createCard("Shock", CardType.INSTANT);

            List<Card> allCards = List.of(dino, land, instant);
            Set<UUID> validIds = Set.of(dino.getId());

            gd.interaction.beginInteraction(new com.github.laxika.magicalvibes.model.PendingInteraction.LibraryRevealChoice(
                    player1Id, new ArrayList<>(allCards), new ArrayList<>(validIds),
                    false, false, false, true, false, 0, null, validIds.size(), "Choose."));
            when(battlefieldEntryService.snapshotEnterTappedTypes(gd)).thenReturn(Set.of());
            stubBatchEntryLeavesLibrary();

            service.handleLibraryRevealChoice(gd, player1, List.of(dino.getId()));

            // Dino should have been put onto battlefield
            verifyBatchEntered(dino);

            // Remaining cards should be on bottom of library (not in graveyard)
            assertThat(gd.playerDecks.get(player1Id)).hasSize(2);
            verify(graveyardService, never()).addCardToGraveyard(any(), any(), any());
        }

        @Test
        @DisplayName("Choosing zero puts all cards on bottom of library")
        void choosingZeroPutsAllOnBottom() {
            Card dino = createCard("Colossal Dreadmaw", CardType.CREATURE);
            Card land = createCard("Forest", CardType.LAND);

            List<Card> allCards = List.of(dino, land);
            Set<UUID> validIds = Set.of(dino.getId());

            gd.interaction.beginInteraction(new com.github.laxika.magicalvibes.model.PendingInteraction.LibraryRevealChoice(
                    player1Id, new ArrayList<>(allCards), new ArrayList<>(validIds),
                    false, false, false, true, false, 0, null, validIds.size(), "Choose."));

            service.handleLibraryRevealChoice(gd, player1, List.of());

            // Nothing put onto battlefield
            verify(battlefieldEntryService, never()).putPermanentOntoBattlefield(any(), any(), any());

            // All cards on bottom of library
            assertThat(gd.playerDecks.get(player1Id)).hasSize(2);
            verify(graveyardService, never()).addCardToGraveyard(any(), any(), any());
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("bottom of their library") && logEntry.plainText().contains("random order")));
        }

        @Test
        @DisplayName("Selected cards go to battlefield and remaining cards are exiled")
        void selectedToBattlefieldRestToExile() {
            Card dino = createCard("Colossal Dreadmaw", CardType.CREATURE);
            Card land = createCard("Forest", CardType.LAND);
            Card instant = createCard("Shock", CardType.INSTANT);

            List<Card> allCards = List.of(dino, land, instant);
            Set<UUID> validIds = Set.of(dino.getId());

            gd.interaction.beginInteraction(new com.github.laxika.magicalvibes.model.PendingInteraction.LibraryRevealChoice(
                    player1Id, new ArrayList<>(allCards), new ArrayList<>(validIds),
                    false, false, false, false, true, 0, null, validIds.size(), "Choose."));
            when(battlefieldEntryService.snapshotEnterTappedTypes(gd)).thenReturn(Set.of());
            stubBatchEntryLeavesLibrary();

            service.handleLibraryRevealChoice(gd, player1, List.of(dino.getId()));

            verifyBatchEntered(dino);
            verify(exileService).exileCard(gd, player1Id, land);
            verify(exileService).exileCard(gd, player1Id, instant);
            verify(graveyardService, never()).addCardToGraveyard(any(), any(), any());
        }
    }

    @Test
    @DisplayName("handleLibraryRevealChoice orders non-random battlefield leftovers on the bottom")
    void selectedToBattlefieldRestToOrderedBottom() {
        Card dino = createCard("Colossal Dreadmaw", CardType.CREATURE);
        Card land = createCard("Forest", CardType.LAND);
        Card instant = createCard("Shock", CardType.INSTANT);
        List<Card> allCards = List.of(dino, land, instant);

        gd.interaction.beginInteraction(new PendingInteraction.LibraryRevealChoice(
                player1Id, new ArrayList<>(allCards), List.of(dino.getId()),
                false, false, true, false, false, 0, null, 1, "Choose."));
        when(battlefieldEntryService.snapshotEnterTappedTypes(gd)).thenReturn(Set.of());
        stubBatchEntryLeavesLibrary();

        service.handleLibraryRevealChoice(gd, player1, List.of(dino.getId()));

        verifyBatchEntered(dino);
        PendingInteraction.LibraryReorder reorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(reorder).isNotNull();
        assertThat(reorder.cards()).containsExactly(land, instant);
        assertThat(reorder.toBottom()).isTrue();
        assertThat(gd.playerDecks.get(player1Id)).isEmpty();
        verify(gameLogService, never()).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().contains("Library is shuffled")));
    }

    // =========================================================================
    // handleLibraryCardChosen — resuming effects queued after the search
    // =========================================================================

    @Nested
    @DisplayName("handleLibraryCardChosen exiling one looked-at card with the rest into hand")
    class ExileOneRestToHand {

        private void beginExileOneRestToHand(Card eligible, List<Card> lookedAt) {
            gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(
                    LibrarySearchParams.builder(player1Id, List.of(eligible))
                            .canFailToFind(true)
                            .sourceCards(new ArrayList<>(lookedAt))
                            .restToHand(true)
                            .shuffleAfterSelection(false)
                            .destination(LibrarySearchDestination.EXILE)
                            .build(),
                    "You may exile a card. Put the rest into your hand.", true));
            gd.pendingEffectResolutionEntry = new StackEntry(StackEntryType.SORCERY_SPELL,
                    createCard("Look source"), player1Id, "Look source", List.of(new DrawCardEffect(1)));
            gd.pendingEffectResolutionIndex = 1;
        }

        @Test
        @DisplayName("Exiles the chosen card as the EXILE step and puts the rest into hand")
        void exilesChosenCardAndPutsRestIntoHand() {
            Card chosen = createCard("Chosen", CardType.CREATURE);
            Card firstRest = createCard("First rest", CardType.LAND);
            Card secondRest = createCard("Second rest", CardType.LAND);
            beginExileOneRestToHand(chosen, List.of(firstRest, chosen, secondRest));
            StackEntry entry = gd.pendingEffectResolutionEntry;

            service.handleLibraryCardChosen(gd, player1, 0);

            verify(exileService).exileCard(gd, player1Id, chosen);
            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds())
                    .containsExactly(chosen.getId());
            assertThat(gd.playerHands.get(player1Id)).containsExactly(firstRest, secondRest);
            verify(effectResolutionService).resolveEffectsFrom(gd, entry, 1);
        }

        @Test
        @DisplayName("Declining exiles nothing and puts every looked-at card into hand")
        void decliningPutsEveryCardIntoHand() {
            Card eligible = createCard("Eligible", CardType.CREATURE);
            Card rest = createCard("Rest", CardType.LAND);
            beginExileOneRestToHand(eligible, List.of(eligible, rest));
            StackEntry entry = gd.pendingEffectResolutionEntry;

            service.handleLibraryCardChosen(gd, player1, -1);

            verify(exileService, never()).exileCard(any(), any(), any(Card.class));
            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds()).isEmpty();
            assertThat(gd.playerHands.get(player1Id)).containsExactly(eligible, rest);
        }
    }

    @Nested
    @DisplayName("handleLibraryCardChosen resuming effects after the search")
    class HandleLibraryCardChosenResumesRemainingEffects {

        private StackEntry entryWithTwoEffects() {
            List<CardEffect> effects = List.of(new DrawCardEffect(1), new DrawCardEffect(1));
            return new StackEntry(StackEntryType.ACTIVATED_ABILITY, createCard("Shefet Monitor"),
                    player1Id, "Shefet Monitor's ability", effects);
        }

        @Test
        @DisplayName("Resumes the effect after the search when one is queued (search-then-draw)")
        void resumesEffectQueuedAfterSearch() {
            stubCardViewFactory();
            when(battlefieldEntryService.snapshotEnterTappedTypes(gd)).thenReturn(Set.of());

            Card plains = createBasicLand("Plains");
            gd.playerDecks.get(player1Id).add(plains);
            beginBasicLandBattlefieldSearch(player1Id, List.of(plains));

            // The reflexive land search is index 0 of the effect list; the cycling draw at index 1
            // has not resolved yet — the search interrupted resolution here.
            StackEntry entry = entryWithTwoEffects();
            gd.pendingEffectResolutionEntry = entry;
            gd.pendingEffectResolutionIndex = 1;

            service.handleLibraryCardChosen(gd, player1, 0);

            verify(effectResolutionService).resolveEffectsFrom(gd, entry, 1);
            verify(inputCompletionService).processMayAbilitiesThenAutoPassPreservingPriority(gd);
        }

        @Test
        @DisplayName("Search as last effect still drains the parked entry via resolveEffectsFrom")
        void searchAsLastEffectStillDrainsParkedEntry() {
            stubCardViewFactory();
            when(battlefieldEntryService.snapshotEnterTappedTypes(gd)).thenReturn(Set.of());

            Card plains = createBasicLand("Plains");
            gd.playerDecks.get(player1Id).add(plains);
            beginBasicLandBattlefieldSearch(player1Id, List.of(plains));

            // Resume index is past the end of the (two-effect) list. The past-the-end drain in
            // resolveEffectsFrom is what clears the parked entry and releases the deferred
            // player-loss check — skipping it leaves the entry dangling (fuzz invariant).
            StackEntry entry = entryWithTwoEffects();
            gd.pendingEffectResolutionEntry = entry;
            gd.pendingEffectResolutionIndex = 2;

            service.handleLibraryCardChosen(gd, player1, 0);

            verify(effectResolutionService).resolveEffectsFrom(gd, entry, 2);
            verify(inputCompletionService).processMayAbilitiesThenAutoPassPreservingPriority(gd);
        }

        @Test
        @DisplayName("Search-to-top completion resumes the parked entry's trailing effects")
        void searchToTopResumesParkedEntry() {
            Card plains = createBasicLand("Plains");
            gd.playerDecks.get(player1Id).add(plains);
            LibrarySearchParams params = LibrarySearchParams.builder(player1Id, List.of(plains))
                    .canFailToFind(true)
                    .destination(LibrarySearchDestination.TOP_OF_LIBRARY)
                    .build();
            gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(
                    params, "Search your library for a card to put on top.", true));

            // Cruel Tutor shape: the trailing "you lose 2 life" waits at index 1.
            StackEntry entry = entryWithTwoEffects();
            gd.pendingEffectResolutionEntry = entry;
            gd.pendingEffectResolutionIndex = 1;

            service.handleLibraryCardChosen(gd, player1, 0);

            verify(effectResolutionService).resolveEffectsFrom(gd, entry, 1);
            verify(inputCompletionService).processMayAbilitiesThenAutoPassPreservingPriority(gd);
        }
    }
    @Nested
    @DisplayName("A library cast for generic mana rather than the card's mana cost")
    class PaidLibraryCast {

        private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostIncreaseSupport costSupport;
        private com.github.laxika.magicalvibes.service.spell.SpellCastingService spells;
        private Card sorcery;

        @BeforeEach
        void castableSorcery() {
            costSupport = mock(com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostIncreaseSupport.class);
            org.springframework.test.util.ReflectionTestUtils.setField(service, "freeCastCostIncreaseSupport",
                    costSupport);
            com.github.laxika.magicalvibes.service.cast.CastingPermissionService permissions =
                    (com.github.laxika.magicalvibes.service.cast.CastingPermissionService)
                            org.springframework.test.util.ReflectionTestUtils.getField(service,
                                    "castingPermissionService");
            sorcery = createCard("Revealed sorcery", CardType.SORCERY);
            gd.playerDecks.get(player1Id).add(sorcery);
            when(gameQueryService.canCastSpellFromZone(gd, sorcery,
                    com.github.laxika.magicalvibes.model.Zone.LIBRARY, player1Id)).thenReturn(true);
            when(permissions.canCastDuringResolution(gd, player1Id, sorcery)).thenReturn(true);
            when(permissions.canCastWithSpellTimingRestriction(gd, player1Id, sorcery)).thenReturn(true);
            when(castingCostService.canPayAdditionalSpellCosts(gd, player1Id, sorcery)).thenReturn(true);
            com.github.laxika.magicalvibes.service.spell.SpellCastingService spells =
                    mock(com.github.laxika.magicalvibes.service.spell.SpellCastingService.class);
            lenient().when(spells.hasRequiredGraveyardTargets(eq(gd), eq(player1Id), eq(sorcery), anyList(), anyInt(), isNull()))
                    .thenReturn(true);
            org.springframework.test.util.ReflectionTestUtils.setField(service, "spellCastingService", spells);
            this.spells = spells;
        }

        @Test
        @DisplayName("Is castable when its base cost with its cost changes can be paid")
        void castableWhenTheBaseCostIsPayable() {
            when(costSupport.payableWithManaAbilities(gd, player1Id, sorcery,
                    com.github.laxika.magicalvibes.model.Zone.LIBRARY, 1)).thenReturn(true);

            assertThat(service.canCastFromLibraryWithoutPaying(gd, player1Id, sorcery, Integer.MAX_VALUE, 1))
                    .isTrue();
        }

        @Test
        @DisplayName("Is not castable when its base cost with its cost changes can't be paid")
        void notCastableWhenTheBaseCostIsUnpayable() {
            when(costSupport.payableWithManaAbilities(gd, player1Id, sorcery,
                    com.github.laxika.magicalvibes.model.Zone.LIBRARY, 1)).thenReturn(false);

            assertThat(service.canCastFromLibraryWithoutPaying(gd, player1Id, sorcery, Integer.MAX_VALUE, 1))
                    .isFalse();
        }

        @Test
        @DisplayName("Is not castable when it can't choose the graveyard cards it must target")
        void notCastableWithoutRequiredGraveyardTargets() {
            lenient().when(costSupport.payableWithManaAbilities(gd, player1Id, sorcery,
                    com.github.laxika.magicalvibes.model.Zone.LIBRARY, 1)).thenReturn(true);
            when(spells.hasRequiredGraveyardTargets(eq(gd), eq(player1Id), eq(sorcery), anyList(), anyInt(), isNull()))
                    .thenReturn(false);

            assertThat(service.canCastFromLibraryWithoutPaying(gd, player1Id, sorcery, Integer.MAX_VALUE, 1))
                    .isFalse();
        }
    }
}
