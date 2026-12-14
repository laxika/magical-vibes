package com.github.laxika.magicalvibes.service.effect.normalfx;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.networking.SessionManager;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RevealTopCardOfLibraryEffectHandlerTest {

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
    @Mock
    private LifeSupport lifeSupport;
    @Mock
    private com.github.laxika.magicalvibes.service.CardRevealService cardRevealService;
    private LibraryRevealSupport libraryRevealSupport;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private RevealTopCardOfLibraryEffectHandler revealTopCardOfLibraryEffectHandler;
    private com.github.laxika.magicalvibes.service.effect.AmountEvaluationService amountEvaluationService;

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
        amountEvaluationService = mock(com.github.laxika.magicalvibes.service.effect.AmountEvaluationService.class);
        lenient().when(amountEvaluationService.evaluate(any(),
                eq(new com.github.laxika.magicalvibes.model.amount.Fixed(1)), any())).thenReturn(1);
        revealTopCardOfLibraryEffectHandler = new RevealTopCardOfLibraryEffectHandler(gameLogService, lifeSupport,
                gameQueryService, amountEvaluationService,
                new com.github.laxika.magicalvibes.service.effect.SubjectResolutionService(gameQueryService,
                        mock(com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService.class),
                        mock(com.github.laxika.magicalvibes.service.target.TargetLegalityService.class)),
                cardRevealService);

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
            @DisplayName("Reveals top card name in log")
            void revealsTopCard() {
                Card topCard = createCard("Grizzly Bears");
                gd.playerDecks.get(player2Id).add(topCard);

                RevealTopCardOfLibraryEffect effect = new RevealTopCardOfLibraryEffect(Subjects.targetPlayer());
                StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, createCard("Aven Windreader"),
                        player1Id, "Aven Windreader", List.of(effect), 0,
                        player2Id, null);

                revealTopCardOfLibraryEffectHandler.resolve(gd, entry, effect);

                verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                        logEntry.plainText().contains("reveals") && logEntry.plainText().contains("Grizzly Bears")));
            }

            @Test
            @DisplayName("Shows the revealed card to every player")
            void showsRevealedCardToEveryPlayer() {
                Card topCard = createCard("Grizzly Bears");
                gd.playerDecks.get(player2Id).add(topCard);

                RevealTopCardOfLibraryEffect effect = new RevealTopCardOfLibraryEffect(Subjects.targetPlayer());
                StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, createCard("Aven Windreader"),
                        player1Id, "Aven Windreader", List.of(effect), 0,
                        player2Id, null);

                revealTopCardOfLibraryEffectHandler.resolve(gd, entry, effect);

                verify(cardRevealService).revealToAllPlayers(gd, player2Id,
                        com.github.laxika.magicalvibes.model.event.GameEventFact.RevealZone.LIBRARY, List.of(topCard));
            }

            @Test
            @DisplayName("Empty library logs appropriately")
            void emptyLibraryLogged() {
                RevealTopCardOfLibraryEffect effect = new RevealTopCardOfLibraryEffect(Subjects.targetPlayer());
                StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, createCard("Aven Windreader"),
                        player1Id, "Aven Windreader", List.of(effect), 0,
                        player2Id, null);

                revealTopCardOfLibraryEffectHandler.resolve(gd, entry, effect);

                verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                        logEntry.plainText().contains("library is empty")));
            }

            @Test
            @DisplayName("Gains life when the revealed card is a land and lifeGainIfLand is set")
            void gainsLifeOnRevealedLand() {
                Card topCard = createCard("Forest", CardType.LAND);
                gd.playerDecks.get(player2Id).add(topCard);

                RevealTopCardOfLibraryEffect effect = new RevealTopCardOfLibraryEffect(Subjects.targetPlayer(), 1);
                Card source = createCard("Prophecy", CardType.SORCERY);
                StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, source,
                        player1Id, "Prophecy", List.of(effect), 0,
                        player2Id, null);

                revealTopCardOfLibraryEffectHandler.resolve(gd, entry, effect);

                verify(lifeSupport).applyGainLife(gd, player1Id, 1, "Prophecy", source, StackEntryType.SORCERY_SPELL);
            }

            @Test
            @DisplayName("No life gain when the revealed card is not a land")
            void noLifeGainOnNonLand() {
                gd.playerDecks.get(player2Id).add(createCard("Grizzly Bears", CardType.CREATURE));

                RevealTopCardOfLibraryEffect effect = new RevealTopCardOfLibraryEffect(Subjects.targetPlayer(), 1);
                StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Prophecy", CardType.SORCERY),
                        player1Id, "Prophecy", List.of(effect), 0,
                        player2Id, null);

                revealTopCardOfLibraryEffectHandler.resolve(gd, entry, effect);

                verifyNoInteractions(lifeSupport);
            }

            @Test
            @DisplayName("Controller owner reveals the controller's own top card even when the entry carries a target")
            void controllerOwnerIgnoresTargetId() {
                gd.playerDecks.get(player1Id).add(createCard("Llanowar Elves"));
                gd.playerDecks.get(player2Id).add(createCard("Grizzly Bears"));

                RevealTopCardOfLibraryEffect effect = new RevealTopCardOfLibraryEffect(Subjects.you());
                StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, createCard("Cruel Deceiver"),
                        player1Id, "Cruel Deceiver", List.of(effect), 0,
                        player2Id, null);

                revealTopCardOfLibraryEffectHandler.resolve(gd, entry, effect);

                verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                        logEntry.plainText().contains("Llanowar Elves")));
                verify(gameLogService, never()).append(eq(gd), argThat((GameLogEntry logEntry) ->
                        logEntry.plainText().contains("Grizzly Bears")));
            }

    @Test
    @DisplayName("A whole-library reveal shows every card of the revealing player's library, counted as theirs")
    void wholeLibraryRevealsEveryCard() {
        List<Card> library = List.of(createCard("Grizzly Bears"), createCard("Llanowar Elves"), createCard("Forest"));
        gd.playerDecks.get(player2Id).addAll(library);
        gd.playerDecks.get(player1Id).add(createCard("Shock"));
        RevealTopCardOfLibraryEffect effect = RevealTopCardOfLibraryEffect.wholeLibrary(Subjects.targetPlayer());
        when(amountEvaluationService.evaluate(any(),
                eq(new com.github.laxika.magicalvibes.model.amount.CardsInLibrary(
                        com.github.laxika.magicalvibes.model.amount.CountScope.CONTROLLER)),
                argThat((com.github.laxika.magicalvibes.service.effect.AmountContext ctx) ->
                        player2Id.equals(ctx.controllerId())))).thenReturn(3);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Mindblaze", CardType.SORCERY),
                player1Id, "Mindblaze", List.of(effect), 0,
                player2Id, null);

        revealTopCardOfLibraryEffectHandler.resolve(gd, entry, effect);

        verify(cardRevealService).revealToAllPlayers(gd, player2Id,
                com.github.laxika.magicalvibes.model.event.GameEventFact.RevealZone.LIBRARY, library);
        org.assertj.core.api.Assertions.assertThat(gd.playerDecks.get(player2Id)).containsExactlyElementsOf(library);
        org.assertj.core.api.Assertions.assertThat(entry.getResolutionResults()
                        .outcome(com.github.laxika.magicalvibes.model.StepKind.REVEAL).objectIds())
                .containsExactlyElementsOf(library.stream().map(Card::getId).toList());
    }
}
