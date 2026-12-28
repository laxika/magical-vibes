package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.CardPicks;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.networking.SessionManager;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.library.LibraryBottomOrderService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LibraryChoiceHandlerServiceTest {

    @Mock private SessionManager sessionManager;
    @Mock private GameQueryService gameQueryService;
    @Mock private GraveyardService graveyardService;
    @Mock private BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    @Mock private GameLogService gameLogService;
    @Mock private CardViewFactory cardViewFactory;
    @Mock private InputCompletionService inputCompletionService;
    @Mock private PlayerInputService playerInputService;
    @Mock private ExileService exileService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.LibrarySearchSupport librarySearchSupport;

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
        service = new LibraryChoiceHandlerService(battlefieldEntryBatchSupport,
                gameQueryService, predicateEvaluationService, inputCompletionService, playerInputService,
                librarySearchSupport,
                new LibrarySelectionService(librarySearchSupport, registry, inputCompletionService, gameLogService,
                        graveyardService, exileService));
        registry.register(new LibraryRevealChoiceInteractionHandler(service));
        registry.register(new LibraryReorderInteractionHandler(
                gameLogService, mock(LibraryBottomOrderService.class), inputCompletionService));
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
        lenient().when(librarySearchSupport.applyOppositionAgentControl(eq(gd), any()))
                .thenAnswer(invocation -> invocation.getArgument(1));
    }

    @Test
    @DisplayName("The answer to a list is handed to the step that asked, and nothing moves")
    void answerGoesBackToTheStep() {
        Card selected = createCard("Private selection", CardType.CREATURE);
        Card remaining = createCard("Private remainder", CardType.LAND);
        gd.playerDecks.get(player1Id).addAll(List.of(selected, remaining));
        StackEntry parked = TestStackDoor.triggered(createCard("Source", CardType.CREATURE), player1Id, "Look",
                List.of());
        parked.setProgress(CardPicks.asking(0, 0, List.of()));
        gd.pendingEffectResolutionEntry = parked;
        gd.interaction.beginInteraction(new PendingInteraction.LibraryRevealChoice(
                player1Id, List.of(selected, remaining), List.of(selected.getId(), remaining.getId()),
                1, 1, "Choose."));

        service.handleLibraryRevealChoice(gd, player1, List.of(selected.getId()));

        assertThat(parked.takeCardPicks(0).answer()).containsExactly(selected.getId());
        assertThat(gd.playerDecks.get(player1Id)).containsExactly(selected, remaining);
        assertThat(gd.playerHands.get(player1Id)).isEmpty();
        verify(inputCompletionService).finish(gd);
        verify(gameLogService, never()).append(eq(gd), any(GameLogEntry.class));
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

    /** A search for one card, over once it is found or left. */
    private void beginSearch(UUID playerId, List<Card> searchCards) {
        lenient().when(librarySearchSupport.atNextPart(eq(gd), any())).thenAnswer(invocation ->
                invocation.<LibrarySearchParams>getArgument(1).withCards(List.of()));
        gd.interaction.beginInteraction(new PendingInteraction.LibrarySearch(
                LibrarySearchParams.builder(playerId, searchCards).canFailToFind(true).remainingCount(1).build(),
                "Search your library for a card.", true));
    }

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
        @DisplayName("A successful pick is recorded for the steps behind the search, and the resolution goes on")
        void successfulPickResumesRemainingEffects() {
            stubCardViewFactory();
            Card plains = createBasicLand("Plains");
            gd.playerDecks.get(player1Id).add(plains);
            beginSearch(player1Id, List.of(plains));

            StackEntry paused = pausedEntryWithTrailingEffect();
            gd.pendingEffectResolutionEntry = paused;
            gd.pendingEffectResolutionIndex = 1;

            service.handleLibraryCardChosen(gd, player1, 0);

            verify(librarySearchSupport).recordFound(eq(gd), eq(paused), argThat(params -> params.found().equals(List.of(plains))));
            assertThat(gd.playerDecks.get(player1Id)).containsExactly(plains);
            verify(inputCompletionService).finish(gd);
        }

        @Test
        @DisplayName("Failing to find ends by going on with the resolution")
        void failToFindResumesRemainingEffects() {
            stubCardViewFactory();
            Card plains = createBasicLand("Plains");
            gd.playerDecks.get(player1Id).add(plains);
            beginSearch(player1Id, List.of(plains));

            StackEntry paused = pausedEntryWithTrailingEffect();
            gd.pendingEffectResolutionEntry = paused;
            gd.pendingEffectResolutionIndex = 1;

            service.handleLibraryCardChosen(gd, player1, -1);

            verify(inputCompletionService).finish(gd);
        }
    }
}
