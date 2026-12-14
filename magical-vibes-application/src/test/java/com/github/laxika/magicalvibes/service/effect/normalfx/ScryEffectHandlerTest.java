package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.networking.SessionManager;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.interaction.ScryInteractionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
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

@ExtendWith(MockitoExtension.class)
class ScryEffectHandlerTest {

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private GameLogService gameLogService;
    @Mock
    private SessionManager sessionManager;
    @Mock
    private CardViewFactory cardViewFactory;
    @Mock
    private BattlefieldEntryService battlefieldEntryService;
    @Mock
    private ExileService exileService;
    private LibraryRevealSupport libraryRevealSupport;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private ScryEffectHandler scryEffectHandler;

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

        libraryRevealSupport = new LibraryRevealSupport(gameLogService,
                InteractionRegistryTestSupport.registryFor(sessionManager, cardViewFactory, gameLogService));
        InteractionHandlerRegistry interactionHandlerRegistry = new InteractionHandlerRegistry(
                () -> mock(com.github.laxika.magicalvibes.service.event.GameMutationCoordinator.class));
        interactionHandlerRegistry.register(new ScryInteractionHandler(
                gameLogService, mock(InputCompletionService.class)));
        scryEffectHandler = new ScryEffectHandler(
                gameLogService,
                interactionHandlerRegistry,
                new AmountEvaluationService(mock(PredicateEvaluationService.class), gameQueryService),
                gameQueryService,
                new com.github.laxika.magicalvibes.service.effect.SubjectResolutionService(gameQueryService,
                        mock(PredicateEvaluationService.class),
                        mock(com.github.laxika.magicalvibes.service.target.TargetLegalityService.class)),
                mock(com.github.laxika.magicalvibes.service.cast.CastingPermissionService.class));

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

        private static Card createCard(String name, CardType type, String manaCost) {
            Card card = createCard(name, type);
            card.setManaCost(manaCost);
            return card;
        }

        private void stubCardViewFactory() {
            lenient().when(cardViewFactory.create(any(Card.class))).thenReturn(mock(CardView.class));
        }

        // =========================================================================
        // resolveRevealTopCardOfLibrary
        // =========================================================================

    @Test
            @DisplayName("Scry 0 does nothing")
            void scryZeroDoesNothing() {
                ScryEffect effect = new ScryEffect(0);
                StackEntry entry = TestStackDoor.triggered(createCard("Some Card"),
                        player1Id, "Some Card", List.of(effect));

                scryEffectHandler.resolve(gd, entry, effect);

                verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
                            }

            @Test
            @DisplayName("Empty library logs scry with empty library")
            void emptyLibraryLogs() {
                ScryEffect effect = new ScryEffect(2);
                StackEntry entry = TestStackDoor.triggered(createCard("Some Card"),
                        player1Id, "Some Card", List.of(effect));

                scryEffectHandler.resolve(gd, entry, effect);

                verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                        logEntry.plainText().contains("scries") && logEntry.plainText().contains("library is empty")));
                assertThat(gd.rulesEvents.pending().stream().flatMap(batch -> batch.events().stream()))
                        .containsExactly(new LibraryEvent.Scried(player1Id, 0, 0));
            }

            @Test
            @DisplayName("Scry 1 enters SCRY state")
            void scryOneEntersScryState() {
                stubCardViewFactory();
                gd.playerDecks.get(player1Id).add(createCard("Grizzly Bears"));

                ScryEffect effect = new ScryEffect(1);
                StackEntry entry = TestStackDoor.triggered(createCard("Some Card"),
                        player1Id, "Some Card", List.of(effect));

                scryEffectHandler.resolve(gd, entry, effect);

                assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.Scry.class);
                verifyNoInteractions(sessionManager);
                verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                        logEntry.plainText().contains("scries 1")));
                            }

            @Test
            @DisplayName("Scry N enters SCRY state with multiple cards")
            void scryMultipleEntersScryState() {
                stubCardViewFactory();
                gd.playerDecks.get(player1Id).add(createCard("Grizzly Bears"));
                gd.playerDecks.get(player1Id).add(createCard("Llanowar Elves"));
                gd.playerDecks.get(player1Id).add(createCard("Lightning Bolt"));

                ScryEffect effect = new ScryEffect(3);
                StackEntry entry = TestStackDoor.triggered(createCard("Some Card"),
                        player1Id, "Some Card", List.of(effect));

                scryEffectHandler.resolve(gd, entry, effect);

                assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.Scry.class);
                verifyNoInteractions(sessionManager);
                verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                        logEntry.plainText().contains("scries 3")));
            }

    @Test
    @DisplayName("An untargeted opponent's scry is arranged by that opponent and is their scry")
    void opponentScryIsArrangedByTheOpponent() {
        gd.playerDecks.get(player2Id).add(createCard("Grizzly Bears"));

        ScryEffect effect = new ScryEffect(1, Subjects.eachOpponent());
        StackEntry entry = TestStackDoor.triggered(createCard("Some Card"),
                player1Id, "Some Card", List.of(effect));

        scryEffectHandler.resolve(gd, entry, effect);

        PendingInteraction.Scry scry = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(scry.playerId()).isEqualTo(player2Id);
        assertThat(scry.libraryOwnerId()).isEqualTo(player2Id);
        assertThat(scry.causesScryTriggers()).isTrue();
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().equals("Player2 scries 1.")));
    }

    @Test
    @DisplayName("Fateseal lets the controller arrange the opponent's library, logged as fatesealing and no scry")
    void fatesealIsArrangedByTheController() {
        Card top = createCard("Grizzly Bears");
        gd.playerDecks.get(player2Id).add(top);
        gd.playerDecks.get(player2Id).add(createCard("Llanowar Elves"));
        gd.playerDecks.get(player2Id).add(createCard("Lightning Bolt"));

        ScryEffect effect = ScryEffect.fateseal(2, Subjects.eachOpponent());
        StackEntry entry = TestStackDoor.triggered(createCard("Some Card"),
                player1Id, "Some Card", List.of(effect));

        scryEffectHandler.resolve(gd, entry, effect);

        PendingInteraction.Scry fateseal = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(fateseal.playerId()).isEqualTo(player1Id);
        assertThat(fateseal.libraryOwnerId()).isEqualTo(player2Id);
        assertThat(fateseal.causesScryTriggers()).isFalse();
        assertThat(fateseal.cards()).hasSize(2).first().isSameAs(top);
        assertThat(gd.playerDecks.get(player2Id)).hasSize(1);
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().equals("Player1 fateseals 2 card(s) of Player2's library.")));
    }

    @Test
    @DisplayName("Fatesealing an empty library logs it and creates no scry event")
    void fatesealEmptyLibraryCreatesNoScryEvent() {
        ScryEffect effect = ScryEffect.fateseal(2, Subjects.eachOpponent());
        StackEntry entry = TestStackDoor.triggered(createCard("Some Card"),
                player1Id, "Some Card", List.of(effect));

        scryEffectHandler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction()).isNull();
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                logEntry.plainText().equals("Player1 fateseals 2, but Player2's library is empty.")));
        assertThat(gd.rulesEvents.pending().stream().flatMap(batch -> batch.events().stream())).isEmpty();
    }

    @Test
    @DisplayName("Fateseal with no opponent chosen looks at no library, not even the controller's own")
    void fatesealWithNoOpponentDoesNothing() {
        gd.playerDecks.get(player1Id).add(createCard("Grizzly Bears"));

        ScryEffect effect = ScryEffect.fateseal(1, Subjects.playersThisWay(StepKind.CHOOSE));
        StackEntry entry = TestStackDoor.triggered(createCard("Some Card"),
                player1Id, "Some Card", List.of(effect));

        scryEffectHandler.resolve(gd, entry, effect);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1Id)).hasSize(1);
        verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
    }
}
