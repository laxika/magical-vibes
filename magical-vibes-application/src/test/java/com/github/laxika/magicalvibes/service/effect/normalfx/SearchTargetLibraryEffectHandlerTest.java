package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.RevealCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SearchTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithPermanentsPredicate;
import com.github.laxika.magicalvibes.networking.SessionManager;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.cast.ActiveStaticEffectStubs;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Behavioural coverage for {@link SearchTargetLibraryEffectHandler}: whose library is searched (the
 * {@code libraryOwner} subject), who searches it, the bound filter, and when a card put into a hand is revealed.
 */
@ExtendWith(MockitoExtension.class)
class SearchTargetLibraryEffectHandlerTest {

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
    private AmountEvaluationService amountEvaluationService;
    @Mock
    private SubjectResolutionService subjectResolutionService;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private SearchTargetLibraryEffectHandler handler;

    @BeforeEach
    void setUp() {
        ActiveStaticEffectStubs.stub(gameQueryService, mock(ConditionEvaluationService.class));
        LibrarySearchSupport support = new LibrarySearchSupport(gameLogService,
                InteractionRegistryTestSupport.registryFor(sessionManager, cardViewFactory, gameLogService),
                gameQueryService);
        ReflectionTestUtils.setField(support, "predicateEvaluationService", predicateEvaluationService);
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        for (UUID playerId : List.of(player1Id, player2Id)) {
            gd.orderedPlayerIds.add(playerId);
            gd.playerIds.add(playerId);
            gd.playerBattlefields.put(playerId, Collections.synchronizedList(new ArrayList<>()));
            gd.playerGraveyards.put(playerId, Collections.synchronizedList(new ArrayList<>()));
            gd.playerHands.put(playerId, Collections.synchronizedList(new ArrayList<>()));
            gd.playerDecks.put(playerId, Collections.synchronizedList(new ArrayList<>()));
        }
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.activePlayerId = player1Id;
        lenient().when(cardViewFactory.create(any(Card.class))).thenReturn(mock(CardView.class));
        lenient().when(amountEvaluationService.evaluate(any(GameData.class), any(), any())).thenReturn(2);
        lenient().when(subjectResolutionService.bindCardSubjects(any(), any(), any(), any()))
                .thenAnswer(invocation -> invocation.getArgument(3));
        handler = new SearchTargetLibraryEffectHandler(support, amountEvaluationService,
                subjectResolutionService);
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private StackEntry entryFor(SearchTargetLibraryEffect effect) {
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card("Search"), player1Id, "Search",
                List.of(effect));
        entry.setResolvingEffectIndex(0);
        return entry;
    }

    @Test
    @DisplayName("Searches the library of the player the library-owner subject names, the controller searching")
    void searchesTheNamedPlayersLibrary() {
        Card first = card("First");
        Card second = card("Second");
        gd.playerDecks.get(player2Id).addAll(List.of(first, second));
        SearchTargetLibraryEffect effect = new SearchTargetLibraryEffect(new Fixed(2), null,
                LibrarySearchDestination.HAND, false)
                .inLibraryOf(Subjects.controllerOf(Subjects.target()));
        StackEntry entry = entryFor(effect);
        when(subjectResolutionService.player(gd, entry, effect, effect.libraryOwner())).thenReturn(player2Id);

        handler.resolve(gd, entry, effect);

        var search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().playerId()).isEqualTo(player1Id);
        assertThat(search.params().targetPlayerId()).isEqualTo(player2Id);
        assertThat(search.params().cards()).containsExactly(first, second);
        assertThat(search.params().remainingCount()).isEqualTo(2);
        assertThat(search.params().canFailToFind()).isFalse();
    }

    @Test
    @DisplayName("A search for any card puts what it finds into a hand without revealing it")
    void unrestrictedSearchToHandDoesNotReveal() {
        gd.playerDecks.get(player2Id).addAll(List.of(card("First"), card("Second")));
        SearchTargetLibraryEffect effect = new SearchTargetLibraryEffect(new Fixed(2), null,
                LibrarySearchDestination.HAND, false);
        StackEntry entry = entryFor(effect);
        when(subjectResolutionService.player(gd, entry, effect, effect.libraryOwner())).thenReturn(player2Id);

        handler.resolve(gd, entry, effect);

        assertThat(entry.getEffectsToResolve()).noneMatch(RevealCardsEffect.class::isInstance);
    }

    @Test
    @DisplayName("A search for a card with a stated quality reveals what it puts into a hand")
    void restrictedSearchToHandReveals() {
        Card named = card("Rory Williams");
        gd.playerDecks.get(player2Id).add(named);
        CardPredicate filter = new CardNamedPredicate("Rory Williams");
        SearchTargetLibraryEffect effect = new SearchTargetLibraryEffect(1, filter,
                LibrarySearchDestination.HAND, true);
        StackEntry entry = entryFor(effect);
        when(subjectResolutionService.player(gd, entry, effect, effect.libraryOwner())).thenReturn(player2Id);
        when(predicateEvaluationService.matchesCardPredicate(eq(named), eq(filter), isNull(), eq(gd), eq(player2Id)))
                .thenReturn(true);

        handler.resolve(gd, entry, effect);

        assertThat(entry.getEffectsToResolve()).anyMatch(RevealCardsEffect.class::isInstance);
    }

    @Test
    @DisplayName("The filter is bound to what its subjects name as the search begins")
    void filterIsBoundBeforeMatching() {
        Card match = card("Grizzly Bears");
        Card other = card("Island");
        gd.playerDecks.get(player2Id).addAll(List.of(other, match));
        CardPredicate unbound = new CardSharesNameWithPermanentsPredicate(Subjects.target());
        CardPredicate bound = new CardNamedPredicate("Grizzly Bears");
        SearchTargetLibraryEffect effect = new SearchTargetLibraryEffect(1, unbound,
                LibrarySearchDestination.BATTLEFIELD_UNDER_SEARCHER, true)
                .inLibraryOf(Subjects.controllerOf(Subjects.target()));
        StackEntry entry = entryFor(effect);
        when(subjectResolutionService.player(gd, entry, effect, effect.libraryOwner())).thenReturn(player2Id);
        when(subjectResolutionService.bindCardSubjects(gd, entry, effect, unbound)).thenReturn(bound);
        when(predicateEvaluationService.matchesCardPredicate(eq(match), eq(bound), isNull(), eq(gd), eq(player2Id))).thenReturn(true);
        when(predicateEvaluationService.matchesCardPredicate(eq(other), eq(bound), isNull(), eq(gd), eq(player2Id))).thenReturn(false);

        handler.resolve(gd, entry, effect);

        var search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).containsExactly(match);
        assertThat(search.params().remainingCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Nothing happens when the library-owner subject names no player")
    void noLibraryOwnerDoesNothing() {
        gd.playerDecks.get(player2Id).add(card("First"));
        SearchTargetLibraryEffect effect = new SearchTargetLibraryEffect(new Fixed(1), null,
                LibrarySearchDestination.HAND, false);
        StackEntry entry = entryFor(effect);
        when(subjectResolutionService.player(gd, entry, effect, effect.libraryOwner())).thenReturn(null);

        handler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player2Id)).hasSize(1);
    }

    @Test
    @DisplayName("Declares a player target only when the library owner is this effect's target player")
    void declaresTargetOnlyForADeclaringOwner() {
        SearchTargetLibraryEffect targetPlayers = new SearchTargetLibraryEffect(1, null,
                LibrarySearchDestination.HAND, false);

        assertThat(targetPlayers.targetSpec()).isNotEqualTo(TargetSpec.NONE);
        assertThat(targetPlayers.inLibraryOf(Subjects.targetPlayerDeclaredElsewhere()).targetSpec())
                .isEqualTo(TargetSpec.NONE);
        assertThat(targetPlayers.inLibraryOf(Subjects.controllerOf(Subjects.target())).targetSpec())
                .isEqualTo(TargetSpec.NONE);
    }
}
