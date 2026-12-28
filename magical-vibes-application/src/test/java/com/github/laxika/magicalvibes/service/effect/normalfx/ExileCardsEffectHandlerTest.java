package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link ExileCardsEffectHandler}. Consolidated from the old
 * {@code ExileTargetPlayerGraveyardEffectHandlerTest}; the remaining scopes are proven by the
 * behavioral card tests (Cemetery Reaper / Thraben Heretic / Conversion Chamber /
 * Ascendant Dustspeaker / Glorious Decay / Purify the Grave for single-card, Deadeye Tracker for
 * opponent-multi, Sentinel Totem for all-players, Phyrexian Scriptures for all-opponents,
 * Curse of Oblivion for own).
 */
@ExtendWith(MockitoExtension.class)
class ExileCardsEffectHandlerTest {

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private GameLogService gameLogService;
    @Mock
    private ExileService exileService;
    @Mock
    private PermanentRemovalService permanentRemovalService;
    @Mock
    private PredicateEvaluationService predicateEvaluationService;
    @Mock
    private GraveyardReturnSupport graveyardReturnSupport;
    @Mock
    private PermanentCounterSupport permanentCounterSupport;
    @Mock
    private SubjectResolutionService subjectResolutionService;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private ExileCardsEffectHandler handler;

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
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player2Id, Collections.synchronizedList(new ArrayList<>()));

        GraveyardService graveyardService = new GraveyardService(
                gameQueryService, gameLogService, exileService, predicateEvaluationService,
                permanentCounterSupport);
        handler = new ExileCardsEffectHandler(gameQueryService, gameLogService, exileService,
                permanentRemovalService, predicateEvaluationService, graveyardReturnSupport, graveyardService,
                subjectResolutionService);
    }

    private static Card createCard(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    @Nested
    @DisplayName("TARGET_PLAYER_ENTIRE — exile target player's whole graveyard")
    class TargetPlayerEntire {

        @Test
        @DisplayName("Exiles all cards from target player's graveyard")
        void exilesEntireGraveyard() {
            Card creature = createCard("Grizzly Bears");
            Card artifact = createCard("Leonin Scimitar");
            gd.playerGraveyards.get(player2Id).addAll(List.of(creature, artifact));

            ExileCardsEffect effect = new ExileCardsEffect(GraveyardExileScope.TARGET_PLAYER_ENTIRE);
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, createCard("Nihil Spellbomb"),
                    player1Id, "Nihil Spellbomb", List.of(effect), 0,
                    player2Id, null);

            handler.resolve(gd, entry, effect);

            assertThat(gd.playerGraveyards.get(player2Id)).isEmpty();
            verify(exileService).exileCard(eq(gd), eq(player2Id),
                    argThat(card -> card.getName().equals("Grizzly Bears")));
            verify(exileService).exileCard(eq(gd), eq(player2Id),
                    argThat(card -> card.getName().equals("Leonin Scimitar")));
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("exiled") && logEntry.plainText().contains("2 cards")));
        }

        @Test
        @DisplayName("Logs message when targeting empty graveyard")
        void logsMessageForEmptyGraveyard() {
            ExileCardsEffect effect = new ExileCardsEffect(GraveyardExileScope.TARGET_PLAYER_ENTIRE);
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, createCard("Nihil Spellbomb"),
                    player1Id, "Nihil Spellbomb", List.of(effect), 0,
                    player2Id, null);

            handler.resolve(gd, entry, effect);

            assertThat(gd.getPlayerExiledCards(player2Id)).isEmpty();
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("already empty")));
        }
    }

    @Nested
    @DisplayName("DYING_CREATURE_CONTROLLER — delayed death trigger context")
    class DyingCreatureController {

        @Test
        @DisplayName("Exiles the dying creature controller's entire graveyard")
        void exilesDyingCreatureControllersGraveyard() {
            gd.playerGraveyards.get(player2Id).addAll(List.of(
                    createCard("Grizzly Bears"), createCard("Shock")));

            ExileCardsEffect effect = new ExileCardsEffect(
                    GraveyardExileScope.DYING_CREATURE_CONTROLLER);
            StackEntry entry = TestStackDoor.triggered(createCard("Burn Away"),
                    player1Id, "Burn Away triggers", List.of(effect), 0,
                    null, null);
            entry.setTriggeringPermanentControllerId(player2Id);

            handler.resolve(gd, entry, effect);

            assertThat(gd.playerGraveyards.get(player2Id)).isEmpty();
            verify(exileService).exileCard(eq(gd), eq(player2Id),
                    argThat(card -> card.getName().equals("Grizzly Bears")));
            verify(exileService).exileCard(eq(gd), eq(player2Id),
                    argThat(card -> card.getName().equals("Shock")));
        }
    }

    @Nested
    @DisplayName("EACH_OPPONENT_KEEP — each opponent keeps N cards, exiles the rest")
    class EachOpponentKeep {

        @Test
        @DisplayName("Prompts opponent to exile (size - keepCount) cards when graveyard exceeds keep count")
        void promptsExileChoiceWhenGraveyardExceedsKeepCount() {
            gd.playerGraveyards.get(player2Id).addAll(List.of(
                    createCard("A"), createCard("B"), createCard("C"), createCard("D")));

            ExileCardsEffect effect = new ExileCardsEffect(2, GraveyardExileScope.EACH_OPPONENT_KEEP);
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, createCard("Watchers of the Dead"),
                    player1Id, "Watchers of the Dead", List.of(effect), 0, null, null);

            handler.resolve(gd, entry, effect);

            // 4 cards, keep 2 -> opponent chooses 2 to exile
            verify(graveyardReturnSupport).beginGraveyardExileChoice(gd, player2Id, 2);
        }

        @Test
        @DisplayName("Exiles nothing and never prompts when opponent has keepCount or fewer cards")
        void keepsEverythingWhenAtOrBelowKeepCount() {
            gd.playerGraveyards.get(player2Id).addAll(List.of(createCard("A"), createCard("B")));

            ExileCardsEffect effect = new ExileCardsEffect(2, GraveyardExileScope.EACH_OPPONENT_KEEP);
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, createCard("Watchers of the Dead"),
                    player1Id, "Watchers of the Dead", List.of(effect), 0, null, null);

            handler.resolve(gd, entry, effect);

            verify(graveyardReturnSupport, never()).beginGraveyardExileChoice(any(), any(), anyInt());
            assertThat(gd.getPlayerExiledCards(player2Id)).isEmpty();
        }

        @Test
        @DisplayName("Does not touch the controller's own graveyard")
        void doesNotTouchControllerGraveyard() {
            gd.playerGraveyards.get(player1Id).addAll(List.of(
                    createCard("A"), createCard("B"), createCard("C"), createCard("D")));

            ExileCardsEffect effect = new ExileCardsEffect(2, GraveyardExileScope.EACH_OPPONENT_KEEP);
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, createCard("Watchers of the Dead"),
                    player1Id, "Watchers of the Dead", List.of(effect), 0, null, null);

            handler.resolve(gd, entry, effect);

            // Controller (player1) is skipped; the only opponent (player2) has an empty graveyard.
            verify(graveyardReturnSupport, never()).beginGraveyardExileChoice(any(), any(), anyInt());
        }
    }

    @Test
    @DisplayName("Tracks all opponent graveyards with the source permanent")
    void tracksAllOpponentsWithSource() {
        Card card = createCard("Grizzly Bears");
        gd.playerGraveyards.get(player2Id).add(card);
        UUID sourcePermanentId = UUID.randomUUID();

        ExileCardsEffect effect = ExileCardsEffect.allOpponentsWithSource();
        StackEntry entry = TestStackDoor.triggered(createCard("Author of Shadows"),
                player1Id, "Author of Shadows", List.of(effect), 0, sourcePermanentId);

        handler.resolve(gd, entry, effect);

        verify(exileService).exileCard(eq(gd), eq(player2Id), eq(card), eq(sourcePermanentId));
        assertThat(gd.playerGraveyards.get(player2Id)).isEmpty();
    }

    @Test
    @DisplayName("Records the number of matching targeted cards exiled")
    void recordsMatchingTargetedExiledCardsInEventValue() {
        Card creature = createCard("Creature");
        Card noncreature = createCard("Noncreature");
        gd.playerGraveyards.get(player2Id).addAll(List.of(creature, noncreature));
        CardPredicate creatureFilter = new CardTruePredicate();

        when(gameQueryService.findCardInGraveyardById(gd, creature.getId())).thenReturn(creature);
        when(gameQueryService.findCardInGraveyardById(gd, noncreature.getId())).thenReturn(noncreature);
        when(gameQueryService.findGraveyardOwnerById(gd, creature.getId())).thenReturn(player2Id);
        when(gameQueryService.findGraveyardOwnerById(gd, noncreature.getId())).thenReturn(player2Id);
        when(predicateEvaluationService.matchesCardPredicate(creature, creatureFilter, null, gd)).thenReturn(true);
        when(predicateEvaluationService.matchesCardPredicate(noncreature, creatureFilter, null, gd)).thenReturn(false);

        ExileCardsEffect effect = new ExileCardsEffect(2, GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD, null, false, false, false, creatureFilter, false);
        StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, createCard("Kaya"),
                player1Id, "Kaya", List.of(effect), List.of(creature.getId(), noncreature.getId()));

        handler.resolve(gd, entry, effect);

        assertThat(entry.getEventValue()).isEqualTo(1);
    }

    @Test
    @DisplayName("Records only matching cards when exiling a target player's whole graveyard")
    void recordsMatchingCardsFromTargetPlayersWholeGraveyard() {
        Card creature = createCard("Creature");
        creature.setType(CardType.CREATURE);
        Card noncreature = createCard("Noncreature");
        noncreature.setType(CardType.SORCERY);
        gd.playerGraveyards.get(player2Id).addAll(List.of(creature, noncreature));
        CardPredicate creatureFilter = new CardTypePredicate(CardType.CREATURE);

        when(predicateEvaluationService.matchesCardPredicate(creature, creatureFilter, null, gd)).thenReturn(true);
        when(predicateEvaluationService.matchesCardPredicate(noncreature, creatureFilter, null, gd)).thenReturn(false);

        ExileCardsEffect effect = new ExileCardsEffect(
                0, GraveyardExileScope.TARGET_PLAYER_ALL_MATCHING, null,
                false, false, false, creatureFilter, false);
        StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, createCard("Grey Host Reinforcements"),
                player1Id, "Grey Host Reinforcements", List.of(effect), 0, player2Id, null);

        handler.resolve(gd, entry, effect);

        assertThat(entry.getEventValue()).isEqualTo(1);
    }

    @Nested
    @DisplayName("CARDS over hand cards — the cards a hand choice or reveal named")
    class HandCards {

        private Card handCard;

        @BeforeEach
        void putCardInHand() {
            handCard = createCard("Lightning Bolt");
            gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>(List.of(handCard))));
        }

        private void subjectNamesHandCard() {
            when(subjectResolutionService.locatedCards(eq(gd), any(), any(), any())).thenReturn(List.of(
                    new SubjectResolutionService.LocatedCard(handCard, Zone.HAND, player2Id)));
        }

        @Test
        @DisplayName("Exiles the named hand card face up and records it as exiled from a hand")
        void exilesNamedHandCard() {
            subjectNamesHandCard();
            ExileCardsEffect effect = ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE));
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Witness the End"),
                    player1Id, "Witness the End", List.of(effect), 0, player2Id, null);

            handler.resolve(gd, entry, effect);

            assertThat(gd.playerHands.get(player2Id)).isEmpty();
            verify(exileService).exileCard(gd, player2Id, handCard);
            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds())
                    .containsExactly(handCard.getId());
            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).fromHand()).isEqualTo(1);
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("Lightning Bolt")
                            && logEntry.plainText().contains("Player2's hand")));
        }

        @Test
        @DisplayName("A face-down exile tracks the card with the source and names no card in the log")
        void exilesHandCardFaceDownWithSource() {
            subjectNamesHandCard();
            UUID sourcePermanentId = UUID.randomUUID();
            ExileCardsEffect effect = ExileCardsEffect
                    .cardsWithSource(Subjects.cardsThisWay(StepKind.CHOOSE)).exiledFaceDown();
            StackEntry entry = TestStackDoor.triggered(createCard("Kheru Mind-Eater"),
                    player1Id, "Kheru Mind-Eater", List.of(effect), 0, sourcePermanentId);

            handler.resolve(gd, entry, effect);

            assertThat(gd.playerHands.get(player2Id)).isEmpty();
            verify(exileService).exileCardFaceDown(gd, player2Id, handCard, sourcePermanentId);
            verify(exileService, never()).exileCard(any(), any(), any());
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("face down")
                            && !logEntry.plainText().contains("Lightning Bolt")));
        }

        @Test
        @DisplayName("A named card that is no longer in the hand is not exiled")
        void skipsCardNoLongerInHand() {
            subjectNamesHandCard();
            gd.playerHands.get(player2Id).clear();
            ExileCardsEffect effect = ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE));
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Witness the End"),
                    player1Id, "Witness the End", List.of(effect), 0, player2Id, null);

            handler.resolve(gd, entry, effect);

            verify(exileService, never()).exileCard(any(), any(), any());
            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds()).isEmpty();
        }

        @Test
        @DisplayName("An until-the-source-leaves exile tracks the card with the source and returns it to its owner's hand")
        void untilSourceLeavesReturnsHandCardToHand() {
            subjectNamesHandCard();
            UUID sourcePermanentId = UUID.randomUUID();
            when(gameQueryService.findPermanentById(gd, sourcePermanentId))
                    .thenReturn(new com.github.laxika.magicalvibes.model.Permanent(createCard("Valki, God of Lies")));
            ExileCardsEffect effect = ExileCardsEffect.cardsUntilSourceLeaves(Subjects.cardsThisWay(StepKind.CHOOSE));
            StackEntry entry = TestStackDoor.triggered(createCard("Valki, God of Lies"),
                    player1Id, "Valki, God of Lies", List.of(effect), 0, sourcePermanentId);

            handler.resolve(gd, entry, effect);

            verify(exileService).exileCard(gd, player2Id, handCard, sourcePermanentId);
            assertThat(gd.exileReturnOnPermanentLeave.get(sourcePermanentId)).singleElement().satisfies(pending -> {
                assertThat(pending.card()).isSameAs(handCard);
                assertThat(pending.controllerId()).isEqualTo(player2Id);
                assertThat(pending.returnToHand()).isTrue();
            });
        }

        @Test
        @DisplayName("An until-the-source-leaves exile moves nothing once the source has left")
        void untilSourceLeavesMovesNothingAfterSourceLeft() {
            subjectNamesHandCard();
            UUID sourcePermanentId = UUID.randomUUID();
            ExileCardsEffect effect = ExileCardsEffect.cardsUntilSourceLeaves(Subjects.cardsThisWay(StepKind.CHOOSE));
            StackEntry entry = TestStackDoor.triggered(createCard("Valki, God of Lies"),
                    player1Id, "Valki, God of Lies", List.of(effect), 0, sourcePermanentId);

            handler.resolve(gd, entry, effect);

            assertThat(gd.playerHands.get(player2Id)).containsExactly(handCard);
            verify(exileService, never()).exileCard(any(), any(), any(), any());
            assertThat(gd.exileReturnOnPermanentLeave).isEmpty();
        }

        @Test
        @DisplayName("Only cards tracked with the source can return when it leaves")
        void untilSourceLeavesNeedsTrackedCards() {
            assertThatThrownBy(() -> new ExileCardsEffect(0, GraveyardExileScope.CARDS, null, false, false, false,
                    null, false, false, false, true, false, false, Subjects.cardsThisWay(StepKind.CHOOSE)))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Only the CARDS scope exiles face down")
        void faceDownNeedsCardsScope() {
            assertThatThrownBy(() -> ExileCardsEffect.fromOwnGraveyard(1, null).exiledFaceDown())
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("CARDS over library cards — the cards a search found, exiled face down")
    class FoundCards {

        private final UUID sourcePermanentId = UUID.randomUUID();
        private Card found;

        @BeforeEach
        void putCardInLibrary() {
            found = createCard("Lightning Bolt");
            gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>(List.of(found))));
            when(subjectResolutionService.locatedCards(eq(gd), any(), any(), any())).thenReturn(List.of(
                    new SubjectResolutionService.LocatedCard(found, Zone.LIBRARY, player1Id)));
        }

        private StackEntry resolveFaceDown(ExileCardsEffect.FaceDown faceDown) {
            ExileCardsEffect effect = ExileCardsEffect.cardsWithSource(Subjects.foundThisWay()).exiledFaceDown(faceDown);
            StackEntry entry = TestStackDoor.triggered(createCard("Mangara's Tome"),
                    player1Id, "Mangara's Tome", List.of(effect), 0, sourcePermanentId);
            handler.resolve(gd, entry, effect);
            assertThat(gd.playerDecks.get(player1Id)).isEmpty();
            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds())
                    .containsExactly(found.getId());
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("face down")
                            && !logEntry.plainText().contains("Lightning Bolt")));
            return entry;
        }

        @Test
        @DisplayName("A card its exiler may look at records who exiled it and may look")
        void exilerMayLook() {
            doAnswer(invocation -> {
                gd.addToExile(player1Id, found, sourcePermanentId, true);
                return null;
            }).when(exileService).exileCardFaceDown(gd, player1Id, found, sourcePermanentId, player1Id);

            resolveFaceDown(ExileCardsEffect.FaceDown.YOU_MAY_LOOK);

            assertThat(gd.exileLookViewers(found.getId())).containsExactly(player1Id);
        }

        @Test
        @DisplayName("A card in a shuffled pile may be looked at by nobody")
        void nobodyLooksAtAPile() {
            doAnswer(invocation -> {
                gd.addToExile(player1Id, found, sourcePermanentId, true);
                return null;
            }).when(exileService).exileCardFaceDown(gd, player1Id, found, sourcePermanentId);

            resolveFaceDown(ExileCardsEffect.FaceDown.SHUFFLED_PILE);

            assertThat(gd.findExiledCard(found.getId()).exiledWithoutLook()).isTrue();
            assertThat(gd.exileLookViewers(found.getId())).isEmpty();
        }
    }

    @Nested
    @DisplayName("Imprint — the exiled target card becomes the source's imprinted card")
    class Imprint {

        @Test
        @DisplayName("An ability's target card is exiled with its source permanent and imprinted on it")
        void abilityImprintsOnSourcePermanent() {
            Card card = createCard("Grizzly Bears");
            gd.playerGraveyards.get(player2Id).add(card);
            UUID sourcePermanentId = UUID.randomUUID();
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(player2Id);

            ExileCardsEffect effect = ExileCardsEffect
                    .exactTargetedFromAnyGraveyard(1, null, true).imprintingOnSource();
            StackEntry entry = TestStackDoor.triggered(createCard("Mirror Golem"),
                    player1Id, "Mirror Golem", List.of(effect), card.getId(), Zone.GRAVEYARD, sourcePermanentId);

            handler.resolve(gd, entry, effect);

            verify(exileService).exileCard(eq(gd), eq(player2Id), eq(card), eq(sourcePermanentId));
            verify(exileService).setImprintedCardOnPermanent(gd, sourcePermanentId, card);
        }

        @Test
        @DisplayName("An imprint exile records the imprint link; the same exile not imprinting records none")
        void imprintRecordsTheImprintLink() {
            Card imprinted = createCard("Grizzly Bears");
            Card tracked = createCard("Hill Giant");
            gd.playerGraveyards.get(player2Id).addAll(List.of(imprinted, tracked));
            UUID sourcePermanentId = UUID.randomUUID();
            for (Card card : List.of(imprinted, tracked)) {
                when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
                when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(player2Id);
                doAnswer(invocation -> {
                    gd.addToExile(player2Id, card, sourcePermanentId);
                    return null;
                }).when(exileService).exileCard(gd, player2Id, card, sourcePermanentId);
            }
            ExileCardsEffect imprint = ExileCardsEffect
                    .exactTargetedFromAnyGraveyard(1, null, true).imprintingOnSource();

            handler.resolve(gd, TestStackDoor.triggered(createCard("Myr Welder"), player1Id, "Myr Welder",
                    List.of(imprint), imprinted.getId(), Zone.GRAVEYARD, sourcePermanentId), imprint);
            handler.resolve(gd, TestStackDoor.triggered(createCard("Myr Welder"), player1Id, "Myr Welder",
                    List.of(imprint.notImprinting()), tracked.getId(), Zone.GRAVEYARD, sourcePermanentId),
                    imprint.notImprinting());

            assertThat(gd.findExiledCard(imprinted.getId()).abilityLink())
                    .isEqualTo(CardSubject.ExiledWithSource.IMPRINT);
            assertThat(gd.findExiledCard(tracked.getId()).sourcePermanentId()).isEqualTo(sourcePermanentId);
            assertThat(gd.findExiledCard(tracked.getId()).abilityLink()).isNull();
            verify(exileService).setImprintedCardOnPermanent(gd, sourcePermanentId, imprinted);
            verify(exileService, never()).setImprintedCardOnPermanent(gd, sourcePermanentId, tracked);
        }

        @Test
        @DisplayName("A spell with no source permanent remembers the exiled card on its own card")
        void spellRemembersTheCardOnItself() {
            Card card = createCard("Lightning Bolt");
            gd.playerGraveyards.get(player1Id).add(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(player1Id);

            ExileCardsEffect effect = ExileCardsEffect
                    .oneTargetFromControllerGraveyardWithSource(null).imprintingOnSource();
            Card spell = createCard("Surge to Victory");
            StackEntry entry = TestStackDoor.triggered(spell, player1Id, "Surge to Victory", List.of(effect),
                    card.getId(), Zone.GRAVEYARD);

            handler.resolve(gd, entry, effect);

            verify(exileService).exileCard(gd, player1Id, card);
            assertThat(gd.getImprintedCard(spell)).isSameAs(card);
        }

        @Test
        @DisplayName("Without imprinting, a tracked target card is not imprinted")
        void trackingAloneDoesNotImprint() {
            Card card = createCard("Grizzly Bears");
            gd.playerGraveyards.get(player2Id).add(card);
            UUID sourcePermanentId = UUID.randomUUID();
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(player2Id);

            ExileCardsEffect effect = ExileCardsEffect.exactTargetedFromAnyGraveyard(1, null, true);
            StackEntry entry = TestStackDoor.triggered(createCard("Ghost Vacuum"),
                    player1Id, "Ghost Vacuum", List.of(effect), card.getId(), Zone.GRAVEYARD, sourcePermanentId);

            handler.resolve(gd, entry, effect);

            verify(exileService).exileCard(eq(gd), eq(player2Id), eq(card), eq(sourcePermanentId));
            verify(exileService, never()).setImprintedCardOnPermanent(any(), any(), any());
        }

        @Test
        @DisplayName("Imprinting is refused for a scope that takes no target card")
        void refusedForNonTargetScope() {
            assertThatThrownBy(() ->
                            ExileCardsEffect.ownAllMatchingWithSource(null).imprintingOnSource())
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
