package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.TargetLibraryAction;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.networking.SessionManager;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.CardRevealService;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link LookAtTopCardsOfTargetLibraryEffectHandler}.
 */
@ExtendWith(MockitoExtension.class)
class LookAtTopCardsOfTargetLibraryEffectHandlerTest {

    @Mock private GameLogService gameLogService;
    @Mock private SessionManager sessionManager;
    @Mock private CardViewFactory cardViewFactory;
    @Mock private CardRevealService cardRevealService;
    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private SubjectResolutionService subjectResolutionService;

    private LookAtTopCardsOfTargetLibraryEffectHandler handler;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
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

        lenient().when(amountEvaluationService.evaluate(any(), any(), any()))
                .thenAnswer(invocation -> ((Fixed) invocation.getArgument(1)).value());

        handler = new LookAtTopCardsOfTargetLibraryEffectHandler(gameLogService,
                InteractionRegistryTestSupport.registryFor(sessionManager, cardViewFactory, gameLogService),
                cardRevealService, amountEvaluationService, subjectResolutionService);
    }

    private static Card createCard(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private void stubCardViewFactory() {
        lenient().when(cardViewFactory.create(any(Card.class))).thenReturn(mock(CardView.class));
    }

    private StackEntry entryTargeting(String cardName, LookAtTopCardsOfTargetLibraryEffect effect) {
        return TestStackDoor.triggered(createCard(cardName),
                player1Id, cardName, List.of(effect), 0, player2Id, null);
    }

    @Test
    @DisplayName("Empty target library logs and stops")
    void emptyLibraryLogs() {
        LookAtTopCardsOfTargetLibraryEffect effect =
                new LookAtTopCardsOfTargetLibraryEffect(2, TargetLibraryAction.LOOK_ONLY);
        handler.resolve(gd, entryTargeting("Orcish Spy", effect), effect);

        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().contains("library is empty")));
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A look at zero cards does nothing at all")
    void zeroCountDoesNothing() {
        gd.playerDecks.get(player2Id).add(createCard("Grizzly Bears"));

        LookAtTopCardsOfTargetLibraryEffect effect =
                new LookAtTopCardsOfTargetLibraryEffect(0, TargetLibraryAction.LOOK_ONLY);
        handler.resolve(gd, entryTargeting("Orcish Spy", effect), effect);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player2Id)).hasSize(1);
        verifyNoInteractions(gameLogService);
    }

    @Nested
    @DisplayName("Look only")
    class LookOnly {

        @Test
        @DisplayName("Count 1 is a blocking acknowledge that keeps the card on top (Dewdrop Spy)")
        void singleCardBlockingLook() {
            stubCardViewFactory();
            gd.playerDecks.get(player2Id).add(createCard("Grizzly Bears"));

            LookAtTopCardsOfTargetLibraryEffect effect =
                    new LookAtTopCardsOfTargetLibraryEffect(1, TargetLibraryAction.LOOK_ONLY);
            handler.resolve(gd, entryTargeting("Dewdrop Spy", effect), effect);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
            PendingInteraction.LibrarySearch search =
                    gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
            assertThat(search.params().destination()).isEqualTo(LibrarySearchDestination.CHOOSE_FOR_STEP);
        }

        @Test
        @DisplayName("Count > 1 is a non-blocking private reveal that leaves the library untouched (Orcish Spy)")
        void multiCardNonBlockingLook() {
            stubCardViewFactory();
            Card a = createCard("Grizzly Bears");
            Card b = createCard("Llanowar Elves");
            gd.playerDecks.get(player2Id).add(a);
            gd.playerDecks.get(player2Id).add(b);

            LookAtTopCardsOfTargetLibraryEffect effect =
                    new LookAtTopCardsOfTargetLibraryEffect(3, TargetLibraryAction.LOOK_ONLY);
            handler.resolve(gd, entryTargeting("Orcish Spy", effect), effect);

            assertThat(gd.playerDecks.get(player2Id)).containsExactly(a, b);
            assertThat(gd.interaction.activeInteraction()).isNull();
            verify(cardRevealService).revealToPlayer(
                    gd, player2Id, GameEventFact.RevealZone.LIBRARY, List.of(a, b), player1Id);
        }
    }

    @Nested
    @DisplayName("Named libraries")
    class NamedLibraries {

        @Test
        @DisplayName("Records the looked-at cards as the LOOK step, each still in its owner's library")
        void recordsLookStep() {
            Card top = createCard("Grizzly Bears");
            Card next = createCard("Llanowar Elves");
            gd.playerDecks.get(player2Id).add(top);
            gd.playerDecks.get(player2Id).add(next);
            LookAtTopCardsOfTargetLibraryEffect effect =
                    LookAtTopCardsOfTargetLibraryEffect.lookingAt(1, Subjects.targetPlayer());
            StackEntry entry = entryTargeting("Jace, the Mind Sculptor", effect);
            when(subjectResolutionService.players(gd, entry, effect, effect.libraries()))
                    .thenReturn(List.of(player2Id));

            handler.resolve(gd, entry, effect);

            var look = entry.getResolutionResults().outcome(StepKind.LOOK);
            assertThat(look.objectIds()).containsExactly(top.getId());
            assertThat(look.playerIds()).containsExactly(player2Id);
            assertThat(look.movedCards()).containsExactly(
                    new MovedCard(top.getId(), top.getId(), Zone.LIBRARY, player2Id));
            assertThat(gd.playerDecks.get(player2Id)).containsExactly(top, next);
            verify(cardRevealService).revealToPlayer(
                    gd, player2Id, GameEventFact.RevealZone.LIBRARY, List.of(top), player1Id);
        }

        @Test
        @DisplayName("An empty library records a LOOK step that looked at nothing")
        void emptyLibraryRecordsNothingLookedAt() {
            LookAtTopCardsOfTargetLibraryEffect effect =
                    LookAtTopCardsOfTargetLibraryEffect.lookingAt(1, Subjects.targetPlayer());
            StackEntry entry = entryTargeting("Jace, the Mind Sculptor", effect);
            when(subjectResolutionService.players(gd, entry, effect, effect.libraries()))
                    .thenReturn(List.of(player2Id));

            handler.resolve(gd, entry, effect);

            assertThat(entry.getResolutionResults().outcome(StepKind.LOOK).objectIds()).isEmpty();
            verifyNoInteractions(cardRevealService);
        }

        @Test
        @DisplayName("Nothing pops up when the next step has the looker choose in the search window")
        void searchWindowShowsTheCards() {
            Card top = createCard("Grizzly Bears");
            gd.playerDecks.get(player2Id).add(top);
            LookAtTopCardsOfTargetLibraryEffect effect =
                    LookAtTopCardsOfTargetLibraryEffect.lookingAt(1, Subjects.targetPlayer());
            StackEntry entry = TestStackDoor.triggered(createCard("Cruel Fate"), player1Id, "Cruel Fate",
                    List.of(effect, ChooseCardEffect.oneOf(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                            .pickingInSearchWindow("Choose one.")), 0, player2Id, null);
            entry.setResolvingEffectIndex(0);
            when(subjectResolutionService.players(gd, entry, effect, effect.libraries()))
                    .thenReturn(List.of(player2Id));

            handler.resolve(gd, entry, effect);

            assertThat(entry.getResolutionResults().outcome(StepKind.LOOK).objectIds()).containsExactly(top.getId());
            verifyNoInteractions(cardRevealService);
        }

        @Test
        @DisplayName("The player named as the looker is shown the cards of their own library")
        void anotherPlayerLooks() {
            Card top = createCard("Grizzly Bears");
            gd.playerDecks.get(player2Id).add(top);
            LookAtTopCardsOfTargetLibraryEffect effect = LookAtTopCardsOfTargetLibraryEffect
                    .lookingAt(1, Subjects.targetPlayer()).by(Subjects.targetPlayerDeclaredElsewhere());
            StackEntry entry = entryTargeting("Ashnod's Cylix", effect);
            when(subjectResolutionService.players(gd, entry, effect, effect.libraries()))
                    .thenReturn(List.of(player2Id));
            when(subjectResolutionService.player(gd, entry, effect, effect.looker())).thenReturn(player2Id);

            handler.resolve(gd, entry, effect);

            verify(cardRevealService).revealToPlayer(
                    gd, player2Id, GameEventFact.RevealZone.LIBRARY, List.of(top), player2Id);
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) -> logEntry.plainText()
                    .equals("Player2 looks at the top card of their library.")));
        }
    }

    @Nested
    @DisplayName("May shuffle")
    class MayShuffle {

        @Test
        @DisplayName("An empty library still offers the shuffle")
        void emptyLibraryStillOffersShuffle() {
            LookAtTopCardsOfTargetLibraryEffect effect =
                    new LookAtTopCardsOfTargetLibraryEffect(5, TargetLibraryAction.MAY_SHUFFLE);

            handler.resolve(gd, entryTargeting("Visions", effect), effect);

            assertThat(gd.pendingMayAbilities).hasSize(1);
            assertThat(gd.pendingMayAbilities.getFirst().description().renderPublic()).contains("shuffle their library");
            assertThat(gd.pendingMayAbilities.getFirst().targetCardId()).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("Queues a may-ability naming the looked-at cards (Visions)")
        void queuesMayAbility() {
            gd.playerDecks.get(player2Id).add(createCard("Grizzly Bears"));
            gd.playerDecks.get(player2Id).add(createCard("Llanowar Elves"));

            LookAtTopCardsOfTargetLibraryEffect effect =
                    new LookAtTopCardsOfTargetLibraryEffect(5, TargetLibraryAction.MAY_SHUFFLE);
            handler.resolve(gd, entryTargeting("Visions", effect), effect);

            assertThat(gd.pendingMayAbilities).hasSize(1);
            assertThat(gd.pendingMayAbilities.getFirst().description().renderPublic()).contains("Grizzly Bears", "Llanowar Elves");
            assertThat(gd.playerDecks.get(player2Id)).hasSize(2);
        }
    }

}
