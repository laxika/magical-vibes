package com.github.laxika.magicalvibes.service.effect.normalfx;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithAPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.networking.SessionManager;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.MovedCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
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
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link LookAtTopCardsEffectHandler}, the collapsed "look at top N, choose some"
 * family (formerly the ChooseOne / ChooseN / PerChargeCounter / MayRevealByPredicate /
 * PutMatchingOnBattlefield / PutOneOnTop records). Nested by flow.
 */
@ExtendWith(MockitoExtension.class)
class LookAtTopCardsEffectHandlerTest {

    @Mock private GameLogService gameLogService;
    @Mock private SessionManager sessionManager;
    @Mock private CardViewFactory cardViewFactory;
    @Mock private GameQueryService gameQueryService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private GraveyardService graveyardService;
    @Mock private LifeSupport lifeSupport;
    @Mock private ExileService exileService;
    @Mock private CardRevealService cardRevealService;

    private LibraryRevealSupport libraryRevealSupport;
    private final com.github.laxika.magicalvibes.service.aura.AuraAttachmentService auraAttachmentService =
            mock(com.github.laxika.magicalvibes.service.aura.AuraAttachmentService.class);
    private LookAtTopCardsEffectHandler handler;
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

        // Fixed amounts resolve to their literal value; anything else (unused here) resolves to 0.
        lenient().when(amountEvaluationService.evaluate(any(), any(), any())).thenAnswer(inv -> {
            DynamicAmount a = inv.getArgument(1);
            return a instanceof Fixed f ? f.value() : 0;
        });
        lenient().doAnswer(inv -> {
            UUID playerId = inv.getArgument(1);
            Card card = inv.getArgument(2);
            gd.playerGraveyards.get(playerId).add(card);
            return null;
        }).when(graveyardService).addCardToGraveyard(
                eq(gd), any(UUID.class), any(Card.class), any(Zone.class));
        lenient().when(graveyardService.addCardsFromLibraryToGraveyard(eq(gd), any(UUID.class), any()))
                .thenAnswer(inv -> {
                    UUID playerId = inv.getArgument(1);
                    List<Card> cards = List.copyOf(inv.getArgument(2));
                    gd.playerGraveyards.get(playerId).addAll(cards);
                    return cards;
                });

        libraryRevealSupport = new LibraryRevealSupport(gameLogService,
                InteractionRegistryTestSupport.registryFor(sessionManager, cardViewFactory, gameLogService));
        InteractionHandlerRegistry interactionHandlerRegistry =
                InteractionRegistryTestSupport.registryFor(sessionManager, cardViewFactory, gameLogService);
        com.github.laxika.magicalvibes.service.effect.SubjectResolutionService subjectResolutionService =
                mock(com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.class);
        lenient().when(subjectResolutionService.bindCardSubjects(any(), any(), any(),
                        any(com.github.laxika.magicalvibes.model.filter.CardPredicate.class)))
                .thenAnswer(inv -> inv.getArgument(3));
        handler = new LookAtTopCardsEffectHandler(gameLogService, libraryRevealSupport, auraAttachmentService, gameQueryService,
                predicateEvaluationService, amountEvaluationService, interactionHandlerRegistry, lifeSupport,
                subjectResolutionService, cardRevealService);
        ReflectionTestUtils.setField(handler, "graveyardService", graveyardService);
    }

    private static Card createCard(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private void stubCardViewFactory() {
        lenient().when(cardViewFactory.create(any(Card.class))).thenReturn(mock(CardView.class));
    }

    private StackEntry entryFor(String cardName, LookAtTopCardsEffect effect) {
        return new StackEntry(StackEntryType.INSTANT_SPELL, createCard(cardName), player1Id, cardName, List.of(effect));
    }

    // =========================================================================
    // Rest on the bottom of the library (Stress Dream / Shrine / Jar of Eyeballs)
    // =========================================================================

    @Nested
    class RestOnBottom {

        @Test
    void lookingAtASingleCardMovesItToHandWithoutPubliclyNamingIt() {
        Card hidden = createCard("Private card");
        gd.playerDecks.get(player1Id).add(hidden);
        LookAtTopCardsEffect effect = new LookAtTopCardsEffect(new Fixed(2), new Fixed(1),
                null, LookDestination.BOTTOM_OF_LIBRARY, false);

        handler.resolve(gd, entryFor("Private look", effect), effect);

        assertThat(gd.playerHands.get(player1Id)).containsExactly(hidden);
        verify(gameLogService, never()).append(eq(gd),
                argThat((GameLogEntry entry) -> entry.plainText().contains("Private card")));
    }

    @Test
        @DisplayName("Empty library logs and stops")
        void emptyLibraryLogs() {
            LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(2));
            handler.resolve(gd, entryFor("Stress Dream", effect), effect);

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) -> logEntry.plainText().contains("library is empty")));
        }

        @Test
        @DisplayName("Single card goes directly to hand, nothing on bottom")
        void singleCardGoesToHand() {
            Card single = createCard("Grizzly Bears");
            gd.playerDecks.get(player1Id).add(single);

            LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(2));
            handler.resolve(gd, entryFor("Stress Dream", effect), effect);

            assertThat(gd.playerHands.get(player1Id)).contains(single);
            assertThat(gd.playerDecks.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Multiple cards enter LIBRARY_REVEAL_CHOICE (not the old hand/top/bottom split)")
        void multipleCardsEntersLibraryRevealChoice() {
            stubCardViewFactory();
            gd.playerDecks.get(player1Id).add(createCard("Grizzly Bears"));
            gd.playerDecks.get(player1Id).add(createCard("Llanowar Elves"));

            LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(2));
            handler.resolve(gd, entryFor("Stress Dream", effect), effect);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryRevealChoice.class);
            PendingInteraction.LibraryRevealChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
            assertThat(choice.reorderRemainingToBottom()).isTrue();
            assertThat(choice.remainingToGraveyard()).isFalse();
            assertThat(choice.maxCount()).isEqualTo(1);
            verifyNoInteractions(sessionManager);
        }

        @Test
        @DisplayName("With no eligible card, the cards looked at are shown to the player before they go to the bottom")
        void showsLookedAtCardsWhenNoneIsEligible() {
            Card single = createCard("Grizzly Bears");
            gd.playerDecks.get(player1Id).add(single);
            LookAtTopCardsEffect effect = new LookAtTopCardsEffect(new Fixed(2), new Fixed(1),
                    new com.github.laxika.magicalvibes.model.filter.CardTypePredicate(
                            com.github.laxika.magicalvibes.model.CardType.LAND),
                    LookDestination.BOTTOM_OF_LIBRARY, false);

            handler.resolve(gd, entryFor("Stress Dream", effect), effect);

            verify(cardRevealService).showLookedAt(gd, player1Id, List.of(single));
            assertThat(gd.playerDecks.get(player1Id)).containsExactly(single);
        }

        @Test
        @DisplayName("Revealed cards aren't shown again when none is eligible")
        void revealedCardsAreNotShownAgain() {
            gd.playerDecks.get(player1Id).add(createCard("Grizzly Bears"));
            LookAtTopCardsEffect effect = new LookAtTopCardsEffect(new Fixed(2), new Fixed(1),
                    new com.github.laxika.magicalvibes.model.filter.CardTypePredicate(
                            com.github.laxika.magicalvibes.model.CardType.LAND),
                    LookDestination.BOTTOM_OF_LIBRARY, true);

            handler.resolve(gd, entryFor("Stress Dream", effect), effect);

            verifyNoInteractions(cardRevealService);
        }

        @Test
        @DisplayName("Zero look count (no counters) does nothing")
        void zeroLookCountDoesNothing() {
            gd.playerDecks.get(player1Id).add(createCard("Grizzly Bears"));

            LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(0));
            handler.resolve(gd, entryFor("Shrine of Piercing Vision", effect), effect);

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
            assertThat(gd.playerDecks.get(player1Id)).hasSize(1);
        }

        @Test
        @DisplayName("All matching cards auto-move to hand and the rest go to the bottom (Lair Delve)")
        void allMatchingAutoMoveToHandRestOnBottom() {
            Card land = createCard("Forest");
            Card spell = createCard("Lightning Bolt");
            gd.playerDecks.get(player1Id).add(land);
            gd.playerDecks.get(player1Id).add(spell);
            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any(), any(), any(), any(), any()))
                    .thenAnswer(inv -> ((Card) inv.getArgument(0)).getName().equals("Forest"));

            LookAtTopCardsEffect effect = new LookAtTopCardsEffect(new Fixed(2), new Fixed(2),
                    new CardTypePredicate(CardType.LAND), LookDestination.BOTTOM_OF_LIBRARY, true);
            handler.resolve(gd, entryFor("Lair Delve", effect), effect);

            assertThat(gd.playerHands.get(player1Id)).containsExactly(land);
            assertThat(gd.playerDecks.get(player1Id)).containsExactly(spell);
            assertThat(gd.interaction.activeInteraction()).isNull();
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("reveals") && logEntry.plainText().contains("Lair Delve")));
        }

        @Test
        @DisplayName("Non-matching cards never reach hand when a predicate is set")
        void noEligibleCardsAllGoToBottom() {
            Card spell1 = createCard("Lightning Bolt");
            Card spell2 = createCard("Shock");
            gd.playerDecks.get(player1Id).add(spell1);
            gd.playerDecks.get(player1Id).add(spell2);
            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(false);

            LookAtTopCardsEffect effect = new LookAtTopCardsEffect(new Fixed(2), new Fixed(2),
                    new CardTypePredicate(CardType.LAND), LookDestination.BOTTOM_OF_LIBRARY, true);
            handler.resolve(gd, entryFor("Lair Delve", effect), effect);

            assertThat(gd.playerHands.get(player1Id)).isEmpty();
            assertThat(gd.interaction.activeInteraction())
                    .isInstanceOf(PendingInteraction.LibraryReorder.class);
        }

        @Test
        @DisplayName("More eligible cards than chooseCount prompts a bottom-rest reveal choice")
        void moreEligibleThanChooseCountPrompts() {
            stubCardViewFactory();
            gd.playerDecks.get(player1Id).add(createCard("Forest"));
            gd.playerDecks.get(player1Id).add(createCard("Mountain"));
            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(true);

            LookAtTopCardsEffect effect = new LookAtTopCardsEffect(new Fixed(2), new Fixed(1),
                    new CardTypePredicate(CardType.LAND), LookDestination.BOTTOM_OF_LIBRARY, false);
            handler.resolve(gd, entryFor("Lair Delve", effect), effect);

            PendingInteraction.LibraryRevealChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
            assertThat(choice.reorderRemainingToBottom()).isTrue();
            assertThat(choice.maxCount()).isEqualTo(1);
        }
    }

    // =========================================================================
    // Rest into the graveyard (Forbidden Alchemy / Dark Bargain / Tower Geist / Tracker's)
    // =========================================================================

    @Nested
    class RestToGraveyard {

        @Test
        @DisplayName("Empty library logs")
        void emptyLibraryLogs() {
            LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseNToHandRestToGraveyard(4, 1);
            handler.resolve(gd, entryFor("Forbidden Alchemy", effect), effect);

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) -> logEntry.plainText().contains("library is empty")));
        }

        @Test
        @DisplayName("Single card goes directly to hand")
        void singleCardGoesToHand() {
            Card single = createCard("Grizzly Bears");
            gd.playerDecks.get(player1Id).add(single);

            LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseNToHandRestToGraveyard(4, 1);
            handler.resolve(gd, entryFor("Forbidden Alchemy", effect), effect);

            assertThat(gd.playerHands.get(player1Id)).contains(single);
            assertThat(gd.playerDecks.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Multiple cards enter LIBRARY_REVEAL_CHOICE with graveyard rest destination")
        void multipleCardsEntersLibraryRevealChoice() {
            stubCardViewFactory();
            gd.playerDecks.get(player1Id).add(createCard("Grizzly Bears"));
            gd.playerDecks.get(player1Id).add(createCard("Llanowar Elves"));
            gd.playerDecks.get(player1Id).add(createCard("Lightning Bolt"));
            gd.playerDecks.get(player1Id).add(createCard("Giant Growth"));

            LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseNToHandRestToGraveyard(4, 1);
            handler.resolve(gd, entryFor("Forbidden Alchemy", effect), effect);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryRevealChoice.class);
            PendingInteraction.LibraryRevealChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
            assertThat(choice.remainingToGraveyard()).isTrue();
            assertThat(choice.minCount()).as("one of them must be put into the hand").isEqualTo(1);
            verifyNoInteractions(sessionManager);
        }

        @Test
        @DisplayName("No eligible cards (predicate matches none) puts all into graveyard")
        void noEligibleCardsToGraveyard() {
            Card a = createCard("Mountain");
            Card b = createCard("Forest");
            gd.playerDecks.get(player1Id).add(a);
            gd.playerDecks.get(player1Id).add(b);
            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(false);

            LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseNToHandRestToGraveyard(
                    2, 1, new CardTypePredicate(CardType.CREATURE), false);
            handler.resolve(gd, entryFor("Tracker's Instincts", effect), effect);

            assertThat(gd.playerGraveyards.get(player1Id)).contains(a, b);
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) -> logEntry.plainText().contains("into their graveyard")));
        }

        @Test
        @DisplayName("Reveal logs a public reveal message")
        void revealLogsPublicly() {
            stubCardViewFactory();
            gd.playerDecks.get(player1Id).add(createCard("Grizzly Bears"));
            gd.playerDecks.get(player1Id).add(createCard("Llanowar Elves"));
            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(true);

            LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseNToHandRestToGraveyard(
                    2, 1, new CardTypePredicate(CardType.CREATURE), true);
            handler.resolve(gd, entryFor("Tracker's Instincts", effect), effect);

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("reveals") && logEntry.plainText().contains("Tracker's Instincts")));
        }

        @Test
        @DisplayName("All matching cards auto-move to hand when chooseCount == lookCount (Mulch)")
        void allMatchingAutoMoveToHand() {
            Card land1 = createCard("Forest");
            Card land2 = createCard("Mountain");
            Card spell = createCard("Lightning Bolt");
            gd.playerDecks.get(player1Id).add(land1);
            gd.playerDecks.get(player1Id).add(spell);
            gd.playerDecks.get(player1Id).add(land2);
            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any(), any(), any(), any(), any()))
                    .thenAnswer(inv -> ((Card) inv.getArgument(0)).getName().contains("Forest")
                            || ((Card) inv.getArgument(0)).getName().contains("Mountain"));

            LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseNToHandRestToGraveyard(
                    3, 3, new CardTypePredicate(CardType.LAND), true);
            handler.resolve(gd, entryFor("Mulch", effect), effect);

            assertThat(gd.playerHands.get(player1Id)).containsExactlyInAnyOrder(land1, land2);
            assertThat(gd.playerGraveyards.get(player1Id)).containsExactly(spell);
            assertThat(gd.interaction.activeInteraction()).isNull();
        }
    }

    // =========================================================================
    // Optional may-reveal to hand (Commune with Nature / Lead the Stampede / Follow the Lumarets)
    // =========================================================================

    @Nested
    class MayRevealToHand {

        @Test
        @DisplayName("Empty library logs")
        void emptyLibraryLogs() {
            LookAtTopCardsEffect effect = LookAtTopCardsEffect.mayRevealOneToHandRestOnBottom(
                    3, new CardTypePredicate(CardType.CREATURE));
            handler.resolve(gd, entryFor("Commune with Nature", effect), effect);

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("library is empty")));
        }

        @Test
        @DisplayName("Any-number 'may reveal' enters LIBRARY_REVEAL_CHOICE")
        void anyNumberEntersRevealChoice() {
            stubCardViewFactory();
            gd.playerDecks.get(player1Id).add(createCard("Grizzly Bears"));
            gd.playerDecks.get(player1Id).add(createCard("Llanowar Elves"));
            gd.playerDecks.get(player1Id).add(createCard("Lightning Bolt"));
            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any(), any(), any(), any(), any()))
                    .thenAnswer(inv -> !((Card) inv.getArgument(0)).getName().contains("Bolt"));

            LookAtTopCardsEffect effect = LookAtTopCardsEffect.mayRevealAnyNumberToHandRestOnBottom(
                    3, new CardTypePredicate(CardType.CREATURE));
            handler.resolve(gd, entryFor("Lead the Stampede", effect), effect);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryRevealChoice.class);
            PendingInteraction.LibraryRevealChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
            assertThat(choice.maxCount()).isEqualTo(2);
            assertThat(choice.reorderRemainingToBottom()).isTrue();
            verifyNoInteractions(sessionManager);
        }

        @Test
        @DisplayName("Bounded 'up to N' caps the pick count (Follow the Lumarets)")
        void boundedUpToCapsCount() {
            stubCardViewFactory();
            gd.playerDecks.get(player1Id).add(createCard("Grizzly Bears"));
            gd.playerDecks.get(player1Id).add(createCard("Llanowar Elves"));
            gd.playerDecks.get(player1Id).add(createCard("Runeclaw Bear"));
            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(true);

            LookAtTopCardsEffect effect = LookAtTopCardsEffect.mayRevealUpToToHandRestOnBottom(
                    3, new CardTypePredicate(CardType.CREATURE), 2);
            handler.resolve(gd, entryFor("Follow the Lumarets", effect), effect);

            PendingInteraction.LibraryRevealChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
            assertThat(choice.maxCount()).isEqualTo(2);
        }
    }

    // =========================================================================
    // May put one matching card onto the battlefield (Mayael / Mitotic Manipulation)
    // =========================================================================

    @Nested
    class MayPutOntoBattlefield {

        @Test
        @DisplayName("Empty library logs")
        void emptyLibraryLogs() {
            LookAtTopCardsEffect effect = LookAtTopCardsEffect.mayPutMatchingOntoBattlefield(
                    7, new CardSharesNameWithAPermanentPredicate());
            handler.resolve(gd, entryFor("Mitotic Manipulation", effect), effect);

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("library is empty")));
        }

        @Test
        @DisplayName("Dynamic mana-value cap filters battlefield candidates")
        void dynamicManaValueCapFiltersCandidates() {
            stubCardViewFactory();
            Card eligible = createCard("Grizzly Bears");
            eligible.setManaCost("{2}");
            Card tooExpensive = createCard("Hill Giant");
            tooExpensive.setManaCost("{3}");
            gd.playerDecks.get(player1Id).add(eligible);
            gd.playerDecks.get(player1Id).add(tooExpensive);
            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any(), any(), any(), any(), any()))
                    .thenReturn(true);

            LookAtTopCardsEffect effect = LookAtTopCardsEffect.mayPutMatchingOntoBattlefieldRestOnBottomRandom(
                    2, new CardTypePredicate(CardType.CREATURE), new Fixed(2));
            handler.resolve(gd, entryFor("Loot, Exuberant Explorer", effect), effect);

            PendingInteraction.LibraryRevealChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
            assertThat(choice).isNotNull();
            assertThat(choice.validCardIds()).containsExactly(eligible.getId());
            assertThat(choice.maxCount()).isEqualTo(1);
            assertThat(choice.randomRemainingToBottom()).isTrue();
        }

        @Test
        @DisplayName("An Aura that could enchant nothing isn't offered for the battlefield")
        void auraWithNothingToEnchantIsNotOffered() {
            stubCardViewFactory();
            Card aura = createCard("Pacifism");
            Card creature = createCard("Grizzly Bears");
            gd.playerDecks.get(player1Id).add(aura);
            gd.playerDecks.get(player1Id).add(creature);
            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any(), any(), any(), any(), any()))
                    .thenReturn(true);
            when(auraAttachmentService.hasNothingToEnchant(gd, aura, player1Id)).thenReturn(true);

            LookAtTopCardsEffect effect = new LookAtTopCardsEffect(
                    new Fixed(2), new Fixed(2), new CardTypePredicate(CardType.CREATURE),
                    LookDestination.EXILE, true, LibrarySearchDestination.BATTLEFIELD, true);
            handler.resolve(gd, entryFor("Look", effect), effect);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class).validCardIds())
                    .containsExactly(creature.getId());
        }

        @Test
        @DisplayName("Any-number battlefield choice can exile the remaining revealed cards")
        void anyNumberBattlefieldChoiceExilesRemainingCards() {
            stubCardViewFactory();
            gd.playerDecks.get(player1Id).add(createCard("Grizzly Bears"));
            gd.playerDecks.get(player1Id).add(createCard("Forest"));
            gd.playerDecks.get(player1Id).add(createCard("Lightning Bolt"));
            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any(), any(), any(), any(), any()))
                    .thenAnswer(inv -> !((Card) inv.getArgument(0)).getName().equals("Lightning Bolt"));

            LookAtTopCardsEffect effect = new LookAtTopCardsEffect(
                    new Fixed(3), new Fixed(3), new CardTypePredicate(CardType.CREATURE),
                    LookDestination.EXILE, true, LibrarySearchDestination.BATTLEFIELD, true);
            handler.resolve(gd, entryFor("Xenagos, the Reveler", effect), effect);

            PendingInteraction.LibraryRevealChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
            assertThat(choice).isNotNull();
            assertThat(choice.remainingToExile()).isTrue();
            assertThat(choice.reorderRemainingToBottom()).isFalse();
            assertThat(choice.randomRemainingToBottom()).isFalse();
        }

        @Test
        @DisplayName("Shuffle-rest battlefield flow remains any-number when only one card is looked at")
        void shuffleRestFlowAllowsChoosingZeroOrOne() {
            stubCardViewFactory();
            Card land = createCard("Forest");
            Card spell = createCard("Lightning Bolt");
            gd.playerDecks.get(player1Id).add(land);
            gd.playerDecks.get(player1Id).add(spell);
            when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any(), any(), any(), any(), any()))
                    .thenAnswer(inv -> inv.getArgument(0) == land);

            LookAtTopCardsEffect effect =
                    LookAtTopCardsEffect.mayPutAnyNumberMatchingOntoBattlefieldTappedShuffleRest(
                            new Fixed(1), new CardTypePredicate(CardType.LAND));
            handler.resolve(gd, entryFor("Famished Worldsire", effect), effect);

            PendingInteraction.LibraryRevealChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
            assertThat(choice).isNotNull();
            assertThat(choice.maxCount()).isEqualTo(1);
            assertThat(choice.minCount()).isZero();
            assertThat(choice.selectedToBattlefieldTapped()).isTrue();
            assertThat(choice.reorderRemainingToBottom()).isFalse();
            assertThat(choice.randomRemainingToBottom()).isFalse();
        }
    }

    @Nested
    @DisplayName("Records the cards it puts into the hand as its CHOOSE step")
    class RecordsChooseStep {

        @Test
        @DisplayName("Begins the CHOOSE step as nothing, replacing an earlier choose step's outcome")
        void beginsAsNothing() {
            LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(2));
            StackEntry entry = entryFor("Stress Dream", effect);
            entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(UUID.randomUUID()), List.of(player1Id)));

            handler.resolve(gd, entry, effect);

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).amount()).isZero();
        }

        @Test
        @DisplayName("A card put into the hand without a prompt is recorded with the hand it went to")
        void unpromptedCardIsRecorded() {
            Card single = createCard("Grizzly Bears");
            gd.playerDecks.get(player1Id).add(single);
            LookAtTopCardsEffect effect = LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(2));
            StackEntry entry = entryFor("Stress Dream", effect);

            handler.resolve(gd, entry, effect);

            StepOutcome chosen = entry.getResolutionResults().outcome(StepKind.CHOOSE);
            assertThat(chosen.objectIds()).containsExactly(single.getId());
            assertThat(chosen.movedCards()).extracting(MovedCard::zone).containsExactly(Zone.HAND);
        }

        @Test
        @DisplayName("A to-hand reveal choice is marked to record its answer")
        void revealChoiceRecordsItsAnswer() {
            stubCardViewFactory();
            gd.playerDecks.get(player1Id).addAll(List.of(createCard("Grizzly Bears"), createCard("Forest")));
            lenient().when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any(), any(),
                    any(), any(), any())).thenReturn(true);
            LookAtTopCardsEffect effect = LookAtTopCardsEffect.mayRevealOneToHandRestOnBottomRandom(
                    5, new CardTypePredicate(CardType.CREATURE));

            handler.resolve(gd, entryFor("Adventure Awaits", effect), effect);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class).recordsChoice())
                    .isTrue();
        }
    }
}
