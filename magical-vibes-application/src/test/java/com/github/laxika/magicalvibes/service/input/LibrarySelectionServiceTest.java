package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SearchLimits;
import com.github.laxika.magicalvibes.model.SearchPart;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LibrarySearchSupport;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class LibrarySelectionServiceTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private InteractionHandlerRegistry interactionHandlerRegistry;
    @Mock private InputCompletionService inputCompletionService;
    @Mock private GameLogService gameLogService;
    @Mock private GraveyardService graveyardService;
    @Mock private ExileService exileService;

    private final UUID searcherId = UUID.randomUUID();
    private final UUID opponentId = UUID.randomUUID();
    private final Player searcher = new Player(searcherId, "Searcher");
    private final Card first = card("First");
    private final Card second = card("Second");
    private final Card other = card("Other");
    private LibrarySelectionService service;
    private GameData gd;
    private StackEntry searching;

    @BeforeEach
    void setUp() {
        service = new LibrarySelectionService(
                new LibrarySearchSupport(gameLogService, interactionHandlerRegistry, gameQueryService), interactionHandlerRegistry,
                inputCompletionService, gameLogService, graveyardService, exileService);
        gd = new GameData(UUID.randomUUID(), "test", searcherId, "Searcher");
        gd.playerIdToName.put(searcherId, "Searcher");
        gd.playerIdToName.put(opponentId, "Opponent");
        gd.playerDecks.put(searcherId, new ArrayList<>(List.of(first, other, second)));
        gd.playerDecks.put(opponentId, new ArrayList<>());
        searching = new StackEntry(StackEntryType.SORCERY_SPELL, card("Source"), searcherId, "Source", List.of());
        gd.pendingEffectResolutionEntry = searching;
    }

    @Test
    @DisplayName("The one card found stays in the library and is the search step, in its library")
    void foundCardStaysInTheLibrary() {
        service.answer(gd, searcher, search(1, List.of()), 0);

        assertThat(gd.playerDecks.get(searcherId)).containsExactly(first, other, second);
        var found = searching.getResolutionResults().outcome(StepKind.SEARCH);
        assertThat(found.objectIds()).containsExactly(first.getId());
        assertThat(found.playerIds()).containsExactly(searcherId);
        assertThat(found.movedCards())
                .containsExactly(new MovedCard(first.getId(), first.getId(), Zone.LIBRARY, searcherId));
        verify(inputCompletionService).finish(gd);
    }

    @Test
    @DisplayName("With picks left the next prompt offers what can still be found and nothing is recorded yet")
    void nextPickOffersWhatCanStillBeFound() {
        service.answer(gd, searcher, search(2, List.of()), 0);

        ArgumentCaptor<PendingInteraction> next = ArgumentCaptor.forClass(PendingInteraction.class);
        verify(interactionHandlerRegistry).begin(eq(gd), next.capture());
        LibrarySearchParams params = ((PendingInteraction.LibrarySearch) next.getValue()).params();
        assertThat(params.cards()).containsExactly(second);
        assertThat(params.found()).containsExactly(first);
        assertThat(params.remainingCount()).isEqualTo(1);
        assertThat(searching.getResolutionResults().outcome(StepKind.SEARCH).happened()).isFalse();
        verify(inputCompletionService, never()).finish(any());
    }

    @Test
    @DisplayName("The search ends with what it found when nothing more can be found")
    void endsWhenNothingMoreCanBeFound() {
        LibrarySearchParams params = search(2, List.of()).params().withCards(List.of(second));

        service.answer(gd, searcher, new PendingInteraction.LibrarySearch(params, "Search", true), 0);

        assertThat(searching.getResolutionResults().outcome(StepKind.SEARCH).objectIds())
                .containsExactly(second.getId());
        verifyNoInteractions(interactionHandlerRegistry);
        verify(inputCompletionService).finish(gd);
    }

    @Test
    @DisplayName("Declining a later pick keeps the cards found before, in the order they were found")
    void decliningKeepsEarlierFinds() {
        service.answer(gd, searcher, search(1, List.of(second, first)), -1);

        assertThat(searching.getResolutionResults().outcome(StepKind.SEARCH).objectIds())
                .containsExactly(second.getId(), first.getId());
        assertThat(gd.playerDecks.get(searcherId)).hasSize(3);
        verify(inputCompletionService).finish(gd);
    }

    @Test
    @DisplayName("Declining the only pick records who searched and nothing found")
    void decliningTheOnlyPickRecordsTheSearcher() {
        service.answer(gd, searcher, search(1, List.of()), -1);

        var found = searching.getResolutionResults().outcome(StepKind.SEARCH);
        assertThat(found.happened()).isFalse();
        assertThat(found.playerIds()).containsExactly(searcherId);
    }

    @Test
    @DisplayName("A found card that has left the library before the search ends is not found this way")
    void foundCardThatLeftTheLibraryIsNotRecorded() {
        gd.playerDecks.get(searcherId).remove(first);

        service.answer(gd, searcher, search(1, List.of(first)), 1);

        assertThat(searching.getResolutionResults().outcome(StepKind.SEARCH).objectIds())
                .containsExactly(second.getId());
    }

    @Test
    @DisplayName("Opposition Agent's player exiles the card found, and the following steps don't see it")
    void oppositionAgentExilesTheFoundCard() {
        Player agent = new Player(opponentId, "Opponent");
        LibrarySearchParams params = search(1, List.of()).params().withDecisionPlayerId(opponentId);

        service.answer(gd, agent, new PendingInteraction.LibrarySearch(params, "Search", true), 0);

        verify(exileService).exileCard(gd, searcherId, first);
        assertThat(gd.playerDecks.get(searcherId)).containsExactly(other, second);
        assertThat(gd.exilePlayPermissionHolders()).containsEntry(first.getId(), opponentId);
        assertThat(searching.getResolutionResults().outcome(StepKind.SEARCH).happened()).isFalse();
    }

    @Test
    @DisplayName("A search that reveals its finds names them all in one line at its end and records the reveal")
    void revealingSearchRevealsAllFindsAtItsEnd() {
        LibrarySearchParams params = search(1, List.of(first)).params().toBuilder().reveals(true).build();

        service.answer(gd, searcher, new PendingInteraction.LibrarySearch(params, "Search", true), 1);

        assertThat(loggedLines()).containsExactly("Searcher reveals First, Second.");
        assertThat(searching.getResolutionResults().outcome(StepKind.REVEAL).objectIds())
                .containsExactly(first.getId(), second.getId());
    }

    @Test
    @DisplayName("A search that doesn't reveal its finds names none of them to the other players")
    void hiddenFindsAreNotNamed() {
        service.answer(gd, searcher, search(1, List.of(first)), 1);

        assertThat(loggedLines()).noneMatch(line -> line.contains("First") || line.contains("Second"));
        assertThat(searching.getResolutionResults().outcome(StepKind.REVEAL).happened()).isFalse();
    }

    @Test
    @DisplayName("A revealing search that finds nothing reveals nothing")
    void revealingSearchFindingNothingRevealsNothing() {
        LibrarySearchParams params = search(1, List.of()).params().toBuilder().reveals(true).build();

        service.answer(gd, searcher, new PendingInteraction.LibrarySearch(params, "Search", true), -1);

        assertThat(loggedLines()).noneMatch(line -> line.contains("reveals"));
        assertThat(searching.getResolutionResults().outcome(StepKind.REVEAL).happened()).isFalse();
    }

    @Test
    @DisplayName("A card that is no longer in the library can't be chosen")
    void missingCardIsRejected() {
        gd.playerDecks.get(searcherId).remove(first);

        assertThatThrownBy(() -> service.answer(gd, searcher, search(1, List.of()), 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not found in library");
        verify(inputCompletionService, never()).finish(any());
    }

    @Test
    @DisplayName("Once a part of the search has its cards the next part is offered, without the cards already found")
    void nextPartIsOfferedAfterAFullPart() {
        service.answer(gd, searcher, search(new SearchPart(SearchLimits.NONE, List.of(first, other), 1,
                "Search your library for another card", true, true)), 0);

        LibrarySearchParams next = offered();
        assertThat(next.cards()).containsExactly(other);
        assertThat(next.found()).containsExactly(first);
        assertThat(next.laterParts()).isEmpty();
        assertThat(searching.getResolutionResults().outcome(StepKind.SEARCH).happened()).isFalse();

        service.answer(gd, searcher, new PendingInteraction.LibrarySearch(next, "Search", true), 0);

        assertThat(searching.getResolutionResults().outcome(StepKind.SEARCH).objectIds())
                .containsExactly(first.getId(), other.getId());
        verify(inputCompletionService).finish(gd);
    }

    @Test
    @DisplayName("Declining the first part of a split search ends it: the cards for the second place come after it")
    void decliningTheFirstPlaceEndsASplitSearch() {
        service.answer(gd, searcher, search(new SearchPart(SearchLimits.NONE, List.of(first, other), 1,
                "Search your library for another card", true, true)), -1);

        verifyNoInteractions(interactionHandlerRegistry);
        assertThat(searching.getResolutionResults().outcome(StepKind.SEARCH).happened()).isFalse();
        verify(inputCompletionService).finish(gd);
    }

    @Test
    @DisplayName("Declining one card of a list still offers the next one of the list")
    void decliningAListedCardOffersTheNext() {
        service.answer(gd, searcher, search(new SearchPart(SearchLimits.NONE, List.of(other), 1,
                "Search your library for another card", true, false)), -1);

        assertThat(offered().cards()).containsExactly(other);
        verify(inputCompletionService, never()).finish(any());
    }

    private LibrarySearchParams offered() {
        ArgumentCaptor<PendingInteraction> next = ArgumentCaptor.forClass(PendingInteraction.class);
        verify(interactionHandlerRegistry).begin(eq(gd), next.capture());
        return ((PendingInteraction.LibrarySearch) next.getValue()).params();
    }

    private PendingInteraction.LibrarySearch search(SearchPart next) {
        return new PendingInteraction.LibrarySearch(search(1, List.of()).params().toBuilder()
                .laterParts(List.of(next)).build(), "Search", true);
    }

    private List<String> loggedLines() {
        ArgumentCaptor<GameLogEntry> lines = ArgumentCaptor.forClass(GameLogEntry.class);
        verify(gameLogService, org.mockito.Mockito.atLeast(0)).append(eq(gd), lines.capture());
        return lines.getAllValues().stream().map(GameLogEntry::plainText).toList();
    }

    private PendingInteraction.LibrarySearch search(int remaining, List<Card> found) {
        return new PendingInteraction.LibrarySearch(LibrarySearchParams.builder(searcherId, List.of(first, second))
                .remainingCount(remaining).canFailToFind(true).found(found)
                .shuffleAfterSelection(false).destination(LibrarySearchDestination.KEEP_IN_LIBRARY).build(),
                "Search", true);
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }
}
