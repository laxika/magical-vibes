package com.github.laxika.magicalvibes.service.effect.normalfx;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.effect.CantSearchLibrariesEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DistantMemoriesEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasAllCardNamesPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.networking.SessionManager;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;

/**
 * Behavioural coverage for {@link SearchLibraryEffectHandler} (the merged library-search handler)
 * plus the {@link DistantMemoriesEffectHandler} handler that shares
 * the {@link LibrarySearchSupport} plumbing (Leonin Arbiter prevention in particular).
 */
@ExtendWith(MockitoExtension.class)
class SearchLibraryEffectHandlerTest {

    @Mock
    private DrawService drawService;
    @Mock
    private GameLogService gameLogService;
    @Mock
    private SessionManager sessionManager;
    @Mock
    private CardViewFactory cardViewFactory;
    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private PredicateEvaluationService predicateEvaluationService;
    @Mock
    private PermanentRemovalService permanentRemovalService;
    @Mock
    private PlayerInputService playerInputService;
    @Mock
    private AmountEvaluationService amountEvaluationService;
    @Mock
    private SubjectResolutionService subjectResolutionService;
    private LibrarySearchSupport support;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private SearchLibraryEffectHandler searchLibraryHandler;
    private DistantMemoriesEffectHandler distantMemoriesHandler;

    @BeforeEach
    void setUp() {
        support = new LibrarySearchSupport(gameLogService,
                InteractionRegistryTestSupport.registryFor(sessionManager, cardViewFactory, gameLogService),
                gameQueryService);
        ReflectionTestUtils.setField(support, "predicateEvaluationService", predicateEvaluationService);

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
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.activePlayerId = player1Id;
        lenient().when(amountEvaluationService.evaluate(any(GameData.class), any(), any())).thenReturn(1);
        // A filter without amounts is bound to itself too.
        lenient().when(amountEvaluationService.bindAmounts(any(), any(CardPredicate.class), any()))
                .thenAnswer(invocation -> invocation.getArgument(1));
        // "You": the resolving entry's controller, as the resolver answers it.
        org.mockito.Mockito.lenient().when(subjectResolutionService.player(any(), any(), any(), any()))
                .thenAnswer(invocation -> ((StackEntry) invocation.getArgument(1)).getControllerId());
        // A filter without subject predicates is bound to itself.
        org.mockito.Mockito.lenient().when(subjectResolutionService.bindCardSubjects(any(), any(), any(), any()))
                .thenAnswer(invocation -> invocation.getArgument(3));
        org.mockito.Mockito.lenient().when(subjectResolutionService.bindCouldEnchant(any(), any(), any(), any(), any(),
                any(), org.mockito.ArgumentMatchers.anyBoolean())).thenAnswer(invocation -> invocation.getArgument(5));
        searchLibraryHandler = new SearchLibraryEffectHandler(gameQueryService, gameLogService,
                support, amountEvaluationService,
                subjectResolutionService);
        distantMemoriesHandler = new DistantMemoriesEffectHandler(drawService, gameLogService, support);
    }

    /** What a search for {@code filter} looks for: a card with every card name is found by any filter too. */
    private static CardPredicate orAnyName(CardPredicate filter) {
        return new CardAnyOfPredicate(List.of(filter, new CardHasAllCardNamesPredicate()));
    }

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

    private static Card createBasicLand(String name) {
        Card card = createCard(name, CardType.LAND);
        card.setSupertypes(Set.of(CardSupertype.BASIC));
        return card;
    }

    private void stubCardViewFactory() {
        lenient().when(cardViewFactory.create(any(Card.class))).thenReturn(mock(CardView.class));
    }

    private Permanent addArbiterToBattlefield(UUID playerId) {
        Card arbiterCard = createCard("Leonin Arbiter");
        CantSearchLibrariesEffect restriction = new CantSearchLibrariesEffect();
        arbiterCard.addStaticEffect(restriction);
        Permanent arbiter = new Permanent(arbiterCard);
        gd.playerBattlefields.get(playerId).add(arbiter);
        when(gameQueryService.activeStaticEffects(gd, CardEffect.class)).thenReturn(
                List.of(new GameQueryService.ActiveStaticEffect<CardEffect>(restriction, arbiter, playerId)));
        return arbiter;
    }

    @Test
    @DisplayName("Filters to matching cards and enters LIBRARY_SEARCH")
    void filtersToMatchingCards() {
        Card plains = createCard("Plains", CardType.LAND);
        Card forest = createCard("Forest", CardType.LAND);
        Card swamp = createCard("Swamp", CardType.LAND);
        Card bears = createCard("Grizzly Bears", CardType.CREATURE);
        gd.playerDecks.get(player1Id).addAll(List.of(plains, forest, swamp, bears));

        CardPredicate filter = new CardNamedPredicate("Test Filter");
        when(predicateEvaluationService.matchesCardPredicate(eq(plains), eq(orAnyName(filter)), isNull(), eq(gd), eq(player1Id))).thenReturn(true);
        when(predicateEvaluationService.matchesCardPredicate(eq(forest), eq(orAnyName(filter)), isNull(), eq(gd), eq(player1Id))).thenReturn(true);
        when(predicateEvaluationService.matchesCardPredicate(eq(swamp), eq(orAnyName(filter)), isNull(), eq(gd), eq(player1Id))).thenReturn(true);
        when(predicateEvaluationService.matchesCardPredicate(eq(bears), eq(orAnyName(filter)), isNull(), eq(gd), eq(player1Id))).thenReturn(false);
        stubCardViewFactory();

        SearchLibraryEffect effect = new SearchLibraryEffect(filter);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Sylvan Scrying"),
                player1Id, "Sylvan Scrying", List.of(effect));
        entry.setResolvingEffectIndex(0);

        searchLibraryHandler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().playerId()).isEqualTo(player1Id);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards()).hasSize(3);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .noneMatch(c -> c.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("Limits a top-third search to the rounded-up top portion of the library")
    void limitsSearchToTopThird() {
        Card first = createCard("First");
        Card second = createCard("Second");
        Card third = createCard("Third");
        Card fourth = createCard("Fourth");
        gd.playerDecks.get(player1Id).addAll(List.of(first, second, third, fourth));
        stubCardViewFactory();

        SearchLibraryEffect effect = SearchLibraryEffect.topThirdOfLibraryToHand();
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Assemble the Team"),
                player1Id, "Assemble the Team", List.of(effect));
        entry.setResolvingEffectIndex(0);

        searchLibraryHandler.resolve(gd, entry, effect);

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactly(first, second);
        assertThat(search.params().topLibraryCardLimit()).isEqualTo(2);
    }

    @Test
    @DisplayName("Deferred-shuffle search leaves the shuffle for a later effect")
    void deferredShuffleSearchLeavesShuffleForLaterEffect() {
        Card card = createCard("Any Card");
        gd.playerDecks.get(player1Id).add(card);
        stubCardViewFactory();

        SearchLibraryEffect effect = SearchLibraryEffect.withDeferredShuffle();
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Gamble"),
                player1Id, "Gamble", List.of(effect));
        entry.setResolvingEffectIndex(0);

        searchLibraryHandler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(entry.getEffectsToResolve()).containsExactly(effect,
                new PutCardsIntoHandEffect(Subjects.foundThisWay()));
    }

    @Test
    @DisplayName("No matching cards shuffles and logs")
    void noMatchingCardsShuffles() {
        Card bears1 = createCard("Grizzly Bears", CardType.CREATURE);
        Card bears2 = createCard("Grizzly Bears", CardType.CREATURE);
        Card bears3 = createCard("Grizzly Bears", CardType.CREATURE);
        gd.playerDecks.get(player1Id).addAll(List.of(bears1, bears2, bears3));

        CardPredicate filter = new CardNamedPredicate("Test Filter");
        when(predicateEvaluationService.matchesCardPredicate(any(Card.class), eq(orAnyName(filter)), isNull(), eq(gd), eq(player1Id))).thenReturn(false);

        SearchLibraryEffect effect = new SearchLibraryEffect(filter);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Sylvan Scrying"),
                player1Id, "Sylvan Scrying", List.of(effect));
        entry.setResolvingEffectIndex(0);

        searchLibraryHandler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().contains("finds no")));
        assertThat(entry.getEffectsToResolve()).last().isEqualTo(new ShuffleLibraryEffect(Subjects.you()));
    }

    @Test
    @DisplayName("Empty library logs without crash")
    void emptyLibraryLogs() {
        CardPredicate filter = new CardNamedPredicate("Test Filter");
        SearchLibraryEffect effect = new SearchLibraryEffect(filter);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Sylvan Scrying"),
                player1Id, "Sylvan Scrying", List.of(effect));
        entry.setResolvingEffectIndex(0);

        searchLibraryHandler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().contains("it is empty")));
    }

    @Test
    @DisplayName("A battlefield search only selects, with the put and the shuffle as the steps behind it")
    void searchToBattlefield() {
        Card plains = createBasicLand("Plains");
        gd.playerDecks.get(player1Id).add(plains);

        CardPredicate filter = new CardNamedPredicate("Test Filter");
        when(predicateEvaluationService.matchesCardPredicate(any(Card.class), eq(orAnyName(filter)), isNull(), eq(gd), eq(player1Id))).thenReturn(true);
        stubCardViewFactory();

        SearchLibraryEffect effect = new SearchLibraryEffect(filter, LibrarySearchDestination.BATTLEFIELD_TAPPED);
        StackEntry entry = searchingEntry(effect);

        searchLibraryHandler.resolve(gd, entry, effect);

        LibrarySearchParams params = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params();
        assertThat(params.onlySelects()).isTrue();
        assertThat(params.shuffleAfterSelection()).isFalse();
        assertThat(params.cards()).containsExactly(plains);
        assertThat(entry.getEffectsToResolve()).containsExactly(effect,
                new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay(), true),
                new ShuffleLibraryEffect(Subjects.you()));
        assertThat(gd.playerDecks.get(player1Id)).containsExactly(plains);
    }

    @Test
    @DisplayName("A battlefield search that finds nothing still leaves its shuffle to the step behind it")
    void battlefieldSearchFindingNothingDoesNotShuffleItself() {
        gd.playerDecks.get(player1Id).add(createCard("Grizzly Bears", CardType.CREATURE));
        CardPredicate filter = new CardNamedPredicate("Test Filter");
        SearchLibraryEffect effect = new SearchLibraryEffect(filter, LibrarySearchDestination.BATTLEFIELD);
        StackEntry entry = searchingEntry(effect);

        searchLibraryHandler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(entry.getEffectsToResolve()).hasSize(3).last().isEqualTo(new ShuffleLibraryEffect(Subjects.you()));
        assertThat(entry.getResolutionResults().outcome(StepKind.SEARCH).playerIds()).containsExactly(player1Id);
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().contains("finds no") && !logEntry.plainText().contains("shuffled")));
    }

    @Test
    @DisplayName("Leonin Arbiter stops a battlefield search, whose shuffle still follows")
    void preventedBattlefieldSearchKeepsItsFollowingSteps() {
        addArbiterToBattlefield(player2Id);
        gd.playerDecks.get(player1Id).add(createBasicLand("Plains"));
        SearchLibraryEffect effect = new SearchLibraryEffect(new CardNamedPredicate("Test Filter"),
                LibrarySearchDestination.BATTLEFIELD);
        StackEntry entry = searchingEntry(effect);

        searchLibraryHandler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(entry.getEffectsToResolve()).hasSize(3).last().isEqualTo(new ShuffleLibraryEffect(Subjects.you()));
        assertThat(entry.getResolutionResults().outcome(StepKind.SEARCH).happened()).isFalse();
    }

    @Test
    @DisplayName("A split search asks for each place in turn; behind it the others move first, then the first card, then the shuffle")
    void splitSearchAsksForEachPlace() {
        Card plains = createBasicLand("Plains");
        Card forest = createBasicLand("Forest");
        gd.playerDecks.get(player1Id).addAll(List.of(plains, forest));
        when(predicateEvaluationService.matchesCardPredicate(any(), any(), isNull(), eq(gd), eq(player1Id))).thenReturn(true);
        when(amountEvaluationService.evaluate(any(GameData.class), any(), any())).thenReturn(2);
        SearchLibraryEffect effect = new SearchLibraryEffect(new Fixed(2), new CardNamedPredicate("Test Filter"),
                LibrarySearchDestination.BATTLEFIELD_TAPPED).withOthersTo(LibrarySearchDestination.HAND);
        StackEntry entry = searchingEntry(effect);

        searchLibraryHandler.resolve(gd, entry, effect);

        LibrarySearchParams params =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params();
        assertThat(params.prompt()).endsWith("and put it onto the battlefield tapped");
        assertThat(params.remainingCount()).isEqualTo(1);
        assertThat(params.reveals()).isTrue();
        assertThat(params.laterParts()).singleElement().satisfies(hand -> {
            assertThat(hand.prompt()).endsWith("to reveal and put into your hand");
            assertThat(hand.count()).isEqualTo(1);
            assertThat(hand.onlyAfterFullPart()).isTrue();
        });
        assertThat(entry.getEffectsToResolve()).containsExactly(effect,
                new PutCardsIntoHandEffect(Subjects.except(Subjects.foundThisWay(),
                        Subjects.topOf(Subjects.foundThisWay(), 1))),
                new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay(), true),
                new ShuffleLibraryEffect(Subjects.you()));
    }

    @Test
    @DisplayName("A prevented \"for each, you may search\" isn't chosen, so nothing follows it, not even the shuffle")
    void preventedOptionalSameNameSearchDoesNotShuffle() {
        addArbiterToBattlefield(player2Id);
        SearchLibraryEffect effect = SearchLibraryEffect.sameNameAsEach(
                Subjects.controlledBy(Subjects.you(), new PermanentTruePredicate()), true, null, LibrarySearchDestination.BATTLEFIELD);
        StackEntry entry = searchingEntry(effect);

        searchLibraryHandler.resolve(gd, entry, effect);

        assertThat(entry.getEffectsToResolve()).containsExactly(effect);
        assertThat(entry.getResolutionResults().outcome(StepKind.SEARCH).happened()).isFalse();
    }

    @Test
    @DisplayName("A library and graveyard search that can't search the library still finds the graveyard's card")
    void preventedLibrarySearchStillSearchesTheGraveyard() {
        addArbiterToBattlefield(player2Id);
        Card inLibrary = createCard("Plains", CardType.LAND);
        Card inGraveyard = createCard("Plains", CardType.LAND);
        gd.playerDecks.get(player1Id).add(inLibrary);
        gd.playerGraveyards.get(player1Id).add(inGraveyard);
        when(predicateEvaluationService.matchesCardPredicate(any(), any(), isNull(), eq(gd), eq(player1Id))).thenReturn(true);
        SearchLibraryEffect effect = new SearchLibraryEffect(new CardNamedPredicate("Plains")).inLibraryAndGraveyard();
        StackEntry entry = searchingEntry(effect);

        searchLibraryHandler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(entry.getResolutionResults().outcome(StepKind.SEARCH).objectIds())
                .containsExactly(inGraveyard.getId());
        assertThat(entry.getEffectsToResolve()).last().isEqualTo(new ShuffleLibraryEffect(Subjects.you()));
    }

    private StackEntry searchingEntry(SearchLibraryEffect effect) {
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Rampant Growth"),
                player1Id, "Rampant Growth", List.of(effect));
        entry.setResolvingEffectIndex(0);
        return entry;
    }

    @Test
    @DisplayName("Leonin Arbiter prevents search without payment")
    void preventsSearchWithoutPayment() {
        addArbiterToBattlefield(player2Id);

        Card plains = createCard("Plains", CardType.LAND);
        gd.playerDecks.get(player1Id).add(plains);

        CardPredicate filter = new CardNamedPredicate("Test Filter");
        SearchLibraryEffect effect = new SearchLibraryEffect(filter);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Sylvan Scrying"),
                player1Id, "Sylvan Scrying", List.of(effect));
        entry.setResolvingEffectIndex(0);

        searchLibraryHandler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().contains("prevented by Leonin Arbiter")));
    }

    @Test
    @DisplayName("Search proceeds when no Leonin Arbiter is present")
    void searchProceedsWithoutArbiter() {
        Card plains = createCard("Plains", CardType.LAND);
        gd.playerDecks.get(player1Id).add(plains);

        CardPredicate filter = new CardNamedPredicate("Test Filter");
        when(predicateEvaluationService.matchesCardPredicate(any(Card.class), eq(orAnyName(filter)), isNull(), eq(gd), eq(player1Id))).thenReturn(true);
        stubCardViewFactory();

        SearchLibraryEffect effect = new SearchLibraryEffect(filter);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Sylvan Scrying"),
                player1Id, "Sylvan Scrying", List.of(effect));
        entry.setResolvingEffectIndex(0);

        searchLibraryHandler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
    }

    @Test
    @DisplayName("Unrestricted search proceeds after paying Leonin Arbiter tax")
    void searchProceedsAfterPayingTax() {
        Permanent arbiter = addArbiterToBattlefield(player2Id);

        Card plains = createCard("Plains", CardType.LAND);
        gd.playerDecks.get(player1Id).add(plains);

        // Simulate paying the Arbiter tax
        gd.turnRecords.paidSearchTaxPermanentIds
                .computeIfAbsent(player1Id, k -> new HashSet<>())
                .add(arbiter.getId());

        stubCardViewFactory();

        SearchLibraryEffect effect = new SearchLibraryEffect();
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Diabolic Tutor"),
                player1Id, "Diabolic Tutor", List.of(effect));
        entry.setResolvingEffectIndex(0);

        searchLibraryHandler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
    }

    @Test
    @DisplayName("Leonin Arbiter prevents a to-battlefield search and leaves the shuffle to the step behind it")
    void preventsBattlefieldSearch() {
        addArbiterToBattlefield(player2Id);

        Card plains = createCard("Plains", CardType.LAND);
        gd.playerDecks.get(player1Id).add(plains);

        int deckSize = gd.playerDecks.get(player1Id).size();

        CardPredicate filter = new CardNamedPredicate("Test Filter");
        SearchLibraryEffect effect = new SearchLibraryEffect(filter, LibrarySearchDestination.BATTLEFIELD_TAPPED);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Rampant Growth"),
                player1Id, "Rampant Growth", List.of(effect));

        entry.setResolvingEffectIndex(0);
        searchLibraryHandler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().contains("prevented by Leonin Arbiter")));
        assertThat(gd.playerDecks.get(player1Id)).hasSize(deckSize);
        // "Then shuffle" still happens, as the step behind the search.
        assertThat(entry.getEffectsToResolve()).last().isInstanceOf(ShuffleLibraryEffect.class);
    }

    @Test
    @DisplayName("Leonin Arbiter prevents Distant Memories search")
    void preventsDistantMemoriesSearch() {
        addArbiterToBattlefield(player2Id);

        gd.playerDecks.get(player1Id).add(createCard("Plains", CardType.LAND));

        DistantMemoriesEffect effect = new DistantMemoriesEffect();
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Distant Memories"),
                player1Id, "Distant Memories", List.of(effect));

        distantMemoriesHandler.resolve(gd, entry, new DistantMemoriesEffect());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().contains("prevented by Leonin Arbiter")));
    }

    @Test
    @DisplayName("A search with following steps can't resolve outside an entry's own effects, where they would be lost")
    void searchWithFollowingStepsNeedsAResolvingEffect() {
        SearchLibraryEffect effect = new SearchLibraryEffect(null, LibrarySearchDestination.BATTLEFIELD);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Search"),
                player1Id, "Search", List.of(effect));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> searchLibraryHandler.resolve(gd, entry, effect))
                .isInstanceOf(IndexOutOfBoundsException.class);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A filter naming the cards revealed earlier is bound before the search starts a reveal of its own")
    void filterReadsAnEarlierReveal() {
        Card match = createCard("Swamp", CardType.LAND);
        gd.playerDecks.get(player1Id).add(match);
        CardPredicate filter = new CardNamedPredicate("Test Filter");
        SearchLibraryEffect effect = new SearchLibraryEffect(filter);
        StackEntry entry = searchingEntry(effect);
        UUID revealedId = UUID.randomUUID();
        entry.recordStep(StepKind.REVEAL, StepOutcome.ofObjects(List.of(revealedId), List.of(player1Id)));
        List<UUID> revealedAtBinding = new ArrayList<>();
        when(subjectResolutionService.bindCardSubjects(any(), any(), any(), any())).thenAnswer(invocation -> {
            revealedAtBinding.addAll(entry.getResolutionResults().outcome(StepKind.REVEAL).objectIds());
            return invocation.getArgument(3);
        });
        when(predicateEvaluationService.matchesCardPredicate(any(Card.class), eq(orAnyName(filter)), isNull(), eq(gd), eq(player1Id))).thenReturn(true);
        stubCardViewFactory();

        searchLibraryHandler.resolve(gd, entry, effect);

        assertThat(revealedAtBinding).containsExactly(revealedId);
        assertThat(entry.getResolutionResults().outcome(StepKind.REVEAL).objectIds()).isEmpty();
    }
}
