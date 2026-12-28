package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.testutil.PrintedCharacteristics;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardPicks;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChooseCardEffectHandlerTest {

    @Mock private LifeSupport lifeSupport;
    @Mock private SubjectResolutionService subjectResolutionService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private ConditionEvaluationService conditionEvaluationService;
    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private PlayerInputService playerInputService;
    @Mock private GameLogService gameLogService;
    @Mock private CardRevealService cardRevealService;
    @Mock private GameQueryService gameQueryService;
    @Mock private AuraAttachmentService auraAttachmentService;
    @Mock private InteractionHandlerRegistry interactionHandlerRegistry;

    private ChooseCardEffectHandler handler;
    private GameData gd;
    private UUID activeId;
    private UUID otherId;
    private StackEntry entry;

    @BeforeEach
    void setUp() {
        handler = new ChooseCardEffectHandler(subjectResolutionService, predicateEvaluationService,
                conditionEvaluationService, amountEvaluationService, playerInputService, gameLogService,
                cardRevealService, gameQueryService, auraAttachmentService,
                interactionHandlerRegistry, lifeSupport);
        PrintedCharacteristics.stubCardTypes(gameQueryService);
        activeId = UUID.randomUUID();
        otherId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", activeId, "Player1");
        gd.playerIdToName.put(activeId, "Player1");
        gd.playerIdToName.put(otherId, "Player2");
        entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), otherId, "Source", List.of());
        gd.pendingEffectResolutionEntry = entry;
        gd.pendingEffectResolutionIndex = -1;
    }

    /** Answers the open choice, or a first choice the step asked for before. */
    private void answer(List<UUID> cardIds) {
        CardPicks open = entry.cardPicks(-1);
        entry.setProgress((open == null ? CardPicks.asking(-1) : open).answered(cardIds));
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    @Nested
    @DisplayName("One card for each quality, a quality offered while its condition holds")
    class ConditionalQualities {

        private final CardPredicate instants = new CardTypePredicate(CardType.INSTANT);
        private final Condition instantCast = Conditions.castSpellThisTurn(instants);
        private final Condition artifactCast = Conditions.castSpellThisTurn(new CardTypePredicate(CardType.ARTIFACT));
        private final ChooseCardEffect choose = ChooseCardEffect.upToOneOfEach(Subjects.revealedThisWay(),
                new ChooseCardEffect.Each(new CardTypePredicate(CardType.ARTIFACT), "an artifact card")
                        .when(artifactCast),
                new ChooseCardEffect.Each(instants, "an instant card").when(instantCast));

        @Test
        @DisplayName("Asks only for the qualities whose condition holds as the step resolves")
        void asksOnlyForQualitiesWhoseConditionHolds() {
            Card instant = card("Instant");
            when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(choose.cards())))
                    .thenReturn(List.of(new LocatedCard(instant, Zone.LIBRARY, otherId)));
            when(subjectResolutionService.player(gd, entry, choose, choose.chooser())).thenReturn(otherId);
            when(conditionEvaluationService.isMet(eq(gd), eq(artifactCast), any())).thenReturn(false);
            when(conditionEvaluationService.isMet(eq(gd), eq(instantCast), any())).thenReturn(true);
            when(predicateEvaluationService.matchesCardPredicate(eq(instant), eq(instants), any(), eq(gd),
                    eq(otherId))).thenReturn(true);

            handler.resolve(gd, entry, choose);

            verify(playerInputService).beginMultiGraveyardChoice(gd, otherId, List.of(instant), 1, 0,
                    "You may choose an instant card.");

            answer(List.of(instant.getId()));
            handler.resolve(gd, entry, choose);

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(instant.getId());
        }
    }

    @Nested
    @DisplayName("A required choice for each quality")
    class OneOfEach {

        private final CardPredicate black = new CardTypePredicate(CardType.INSTANT);
        private final CardPredicate red = new CardTypePredicate(CardType.SORCERY);
        private final Card both = card("Both");
        private final Card other = card("Other");

        private ChooseCardEffect choice() {
            return ChooseCardEffect.oneOfEach(Subjects.revealedThisWay(),
                    new ChooseCardEffect.Each(black, "a black card"), new ChooseCardEffect.Each(red, "a red card"));
        }

        private void candidates(ChooseCardEffect choose) {
            when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(choose.cards())))
                    .thenReturn(List.of(new LocatedCard(both, Zone.LIBRARY, otherId),
                            new LocatedCard(other, Zone.LIBRARY, otherId)));
            when(subjectResolutionService.player(gd, entry, choose, choose.chooser())).thenReturn(otherId);
            when(predicateEvaluationService.matchesCardPredicate(any(Card.class), any(CardPredicate.class), any(),
                    eq(gd), eq(otherId))).thenReturn(true);
        }

        @Test
        @DisplayName("Offers the card chosen for one quality again for the next, and records it once")
        void offersTheChosenCardAgain() {
            ChooseCardEffect choose = choice();
            candidates(choose);

            handler.resolve(gd, entry, choose);
            verify(playerInputService).beginMultiGraveyardChoice(gd, otherId, List.of(both, other), 1, 1,
                    "Choose a black card.");

            answer(List.of(both.getId()));
            handler.resolve(gd, entry, choose);
            verify(playerInputService).beginMultiGraveyardChoice(gd, otherId, List.of(both, other), 1, 1,
                    "Choose a red card.");

            answer(List.of(both.getId()));
            handler.resolve(gd, entry, choose);

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(both.getId());
        }

        @Test
        @DisplayName("A card of both qualities chosen for the first leaves the next still to be filled by another")
        void theNextQualityMayStillBeFilledByAnotherCard() {
            ChooseCardEffect choose = choice();
            candidates(choose);

            handler.resolve(gd, entry, choose);
            answer(List.of(both.getId()));
            handler.resolve(gd, entry, choose);
            answer(List.of(other.getId()));
            handler.resolve(gd, entry, choose);

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactlyInAnyOrder(both.getId(), other.getId());
        }

        @Test
        @DisplayName("Where the cards leave those chosen among, the card left for the next quality is taken unasked")
        void offeredOnceTheChosenCardIsNotOfferedAgain() {
            ChooseCardEffect choose = choice().offeringEachOnce();
            candidates(choose);

            handler.resolve(gd, entry, choose);
            answer(List.of(both.getId()));
            handler.resolve(gd, entry, choose);

            verify(playerInputService, never()).beginMultiGraveyardChoice(gd, otherId, List.of(both, other), 1, 1,
                    "Choose a red card.");
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactlyInAnyOrder(both.getId(), other.getId());
        }
    }

    @Nested
    @DisplayName("A choice that reveals the chosen card")
    class Revealing {

        private final ChooseCardEffect revealOne = ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.LOOK), 1,
                "a card to reveal").revealing();

        @Test
        @DisplayName("Reveals the chosen library card to every player and records it as revealed")
        void revealsTheChosenCard() {
            Card looked = card("Looked");
            when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class),
                    eq(revealOne.cards()))).thenReturn(List.of(new LocatedCard(looked, Zone.LIBRARY, otherId)));
            when(subjectResolutionService.player(gd, entry, revealOne, revealOne.chooser())).thenReturn(otherId);
            answer(List.of(looked.getId()));

            handler.resolve(gd, entry, revealOne);

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(looked.getId());
            assertThat(entry.getResolutionResults().outcome(StepKind.REVEAL).objectIds())
                    .containsExactly(looked.getId());
            verify(cardRevealService).revealToAllPlayers(gd, otherId,
                    com.github.laxika.magicalvibes.model.event.GameEventFact.RevealZone.LIBRARY, List.of(looked));
        }

        @Test
        @DisplayName("Choosing none reveals nothing")
        void choosingNoneRevealsNothing() {
            Card looked = card("Looked");
            when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class),
                    eq(revealOne.cards()))).thenReturn(List.of(new LocatedCard(looked, Zone.LIBRARY, otherId)));
            when(subjectResolutionService.player(gd, entry, revealOne, revealOne.chooser())).thenReturn(otherId);
            answer(List.of());

            handler.resolve(gd, entry, revealOne);

            assertThat(entry.getResolutionResults().outcome(StepKind.REVEAL).objectIds()).isEmpty();
            verify(cardRevealService, never()).revealToAllPlayers(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Only a choice among cards their chooser alone saw is revealed")
        void onlyHiddenCardsAreRevealed() {
            assertThatThrownBy(() -> ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.MILL), 1, "a card")
                    .revealing())
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Who chose the card")
    class WhoChose {

        private final ChooseCardEffect exileOne = ChooseCardEffect.oneOf(Subjects.revealedThisWay(), "a card to exile")
                .by(Subjects.playersThisWay(StepKind.CHOOSE));

        private Card onlyCandidateChosenBy(UUID chooserId) {
            Card revealed = card("Revealed");
            when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class),
                    eq(exileOne.cards()))).thenReturn(List.of(new LocatedCard(revealed, Zone.LIBRARY, otherId)));
            when(subjectResolutionService.player(gd, entry, exileOne, exileOne.chooser())).thenReturn(chooserId);
            when(amountEvaluationService.evaluate(eq(gd), eq(exileOne.count()), any())).thenReturn(1);
            handler.resolve(gd, entry, exileOne);
            return revealed;
        }

        @Test
        @DisplayName("A card another player chose names that player as its chooser")
        void anotherPlayersChoiceNamesThatPlayer() {
            Card revealed = onlyCandidateChosenBy(activeId);

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).whoChose(revealed.getId(), otherId))
                    .containsExactly(activeId);
        }

        @Test
        @DisplayName("A card the controller chose keeps no choices and names the controller")
        void controllersChoiceKeepsNoChoices() {
            Card revealed = onlyCandidateChosenBy(otherId);

            var outcome = entry.getResolutionResults().outcome(StepKind.CHOOSE);
            assertThat(outcome.choices()).isEmpty();
            assertThat(outcome.whoChose(revealed.getId(), otherId)).containsExactly(otherId);
        }
    }

    @Nested
    @DisplayName("A card picked in the chooser's own hand")
    class PickedInHand {

        private final Card land = card("Land");
        private final Card spell = card("Spell");
        private final Card creature = card("Creature");

        private void candidates(ChooseCardEffect choose, List<LocatedCard> cards, int count) {
            gd.playerHands.put(otherId, new java.util.ArrayList<>(List.of(land, spell, creature)));
            when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(choose.cards())))
                    .thenReturn(cards);
            when(subjectResolutionService.player(gd, entry, choose, choose.chooser())).thenReturn(otherId);
            when(amountEvaluationService.evaluate(eq(gd), eq(choose.count()), any())).thenReturn(count);
        }

        private LocatedCard inHand(Card card) {
            return new LocatedCard(card, Zone.HAND, otherId);
        }

        private PendingInteraction.HandCardPick lastPick(int times) {
            ArgumentCaptor<PendingInteraction> asked = ArgumentCaptor.forClass(PendingInteraction.class);
            verify(interactionHandlerRegistry, times(times)).begin(eq(gd), asked.capture());
            return (PendingInteraction.HandCardPick) asked.getValue();
        }

        @Test
        @DisplayName("One card of the chooser's hand is picked there, which declining leaves alone")
        void oneCardIsPickedInTheHand() {
            ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInYourHand(null), 1, "a card").pickingInHand();
            candidates(choose, List.of(inHand(land), inHand(creature)), 1);

            handler.resolve(gd, entry, choose);

            PendingInteraction.HandCardPick pick = lastPick(1);
            assertThat(pick.playerId()).isEqualTo(otherId);
            assertThat(pick.isFromOwnHand()).isTrue();
            assertThat(pick.validIndices()).containsExactly(0, 2);
            assertThat(pick.canDecline()).isTrue();
            assertThat(entry.cardPicks(-1).open()).isTrue();
            verifyNoInteractions(playerInputService);

            handler.completeCards(gd, entry, null, choose, List.of(creature));
            handler.resolve(gd, entry, choose);

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(creature.getId());
        }

        @Test
        @DisplayName("A pick that isn't optional can't be declined")
        void aRequiredPickCannotBeDeclined() {
            ChooseCardEffect choose = ChooseCardEffect.oneOf(Subjects.cardsInYourHand(null), "a card").pickingInHand();
            candidates(choose, List.of(inHand(land), inHand(creature)), 1);

            handler.resolve(gd, entry, choose);

            assertThat(lastPick(1).canDecline()).isFalse();
        }

        @Test
        @DisplayName("Cards of another zone among those offered are shown in a list")
        void cardsOfTwoZonesAreListed() {
            ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInYourHand(null), 1, "a card").pickingInHand();
            Card buried = card("Buried");
            candidates(choose, List.of(inHand(land), new LocatedCard(buried, Zone.GRAVEYARD, otherId)), 1);

            handler.resolve(gd, entry, choose);

            verify(playerInputService).beginMultiGraveyardChoice(gd, otherId, List.of(land, buried), 1, 0,
                    "You may choose a card.");
            verifyNoInteractions(interactionHandlerRegistry);
        }

        @Test
        @DisplayName("Of cards chosen in a hand and a graveyard, the log names the graveyard card and only counts the one in hand")
        void aChoiceOverTwoZonesNamesOnlyTheGraveyardCard() {
            ChooseCardEffect choose = ChooseCardEffect.upTo(
                    Subjects.allOf(Subjects.cardsInYourHand(null), Subjects.cardsInYourGraveyard(null)), 2, "cards");
            Card buried = card("Buried");
            candidates(choose, List.of(inHand(land), new LocatedCard(buried, Zone.GRAVEYARD, otherId)), 2);

            handler.resolve(gd, entry, choose);
            handler.completeCards(gd, entry, null, choose, List.of(land, buried));
            handler.resolve(gd, entry, choose);

            ArgumentCaptor<GameLogEntry> lines = ArgumentCaptor.forClass(GameLogEntry.class);
            verify(gameLogService, times(2)).append(eq(gd), lines.capture());
            assertThat(lines.getAllValues()).extracting(GameLogEntry::plainText)
                    .containsExactly("Cards in Player2's hand are chosen.", "Player2 chooses Buried.");
        }

        @Test
        @DisplayName("A hand's cards are shown in a list where the choice isn't made in the hand")
        void aPlainChoiceListsTheHandsCards() {
            ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInYourHand(null), 1, "a card");
            candidates(choose, List.of(inHand(land), inHand(creature)), 1);

            handler.resolve(gd, entry, choose);

            verify(playerInputService).beginMultiGraveyardChoice(gd, otherId, List.of(land, creature), 1, 0,
                    "You may choose a card.");
            verifyNoInteractions(interactionHandlerRegistry);
        }

        @Test
        @DisplayName("Any number of cards are picked one at a time until the chooser stops, as one choice")
        void pickedOneAtATimeUntilTheChooserStops() {
            ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInYourHand(null), 3, "a card")
                    .pickingInHand();
            candidates(choose, List.of(inHand(land), inHand(spell), inHand(creature)), 3);

            handler.resolve(gd, entry, choose);
            assertThat(lastPick(1).validIndices()).containsExactly(0, 1, 2);
            handler.completeCards(gd, entry, null, choose, List.of(spell));
            handler.resolve(gd, entry, choose);
            assertThat(lastPick(2).validIndices()).containsExactly(0, 2);
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds()).isEmpty();
            handler.completeCards(gd, entry, null, choose, List.of());
            handler.resolve(gd, entry, choose);

            verify(interactionHandlerRegistry, times(2)).begin(any(), any());
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(spell.getId());
        }

        @Test
        @DisplayName("The most cards that may be picked is said while the chooser could pick more")
        void thePromptSaysHowManyMayBePicked() {
            ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInYourHand(null), 2, "a card")
                    .pickingInHand();
            candidates(choose, List.of(inHand(land), inHand(spell), inHand(creature)), 2);

            handler.resolve(gd, entry, choose);
            assertThat(lastPick(1).prompt().renderPublic()).isEqualTo("You may choose a card (up to 2).");
            handler.completeCards(gd, entry, null, choose, List.of(spell));
            handler.resolve(gd, entry, choose);

            assertThat(lastPick(2).prompt().renderPublic())
                    .isEqualTo("You may choose a card (up to 2, 1 chosen so far).");
        }

        @Test
        @DisplayName("A choice isn't held to what the next choice's cards are put onto the battlefield for")
        void aPutAfterAnotherChoiceDoesNotLimitThisOne() {
            ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInYourHand(null), 1, "a card").pickingInHand();
            entry.insertEffectsToResolve(0, List.of(choose, ChooseCardEffect.upTo(Subjects.cardsInYourHand(null), 2, "cards"),
                    new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))));
            entry.setResolvingEffectIndex(0);
            candidates(choose, List.of(inHand(land), inHand(creature)), 1);

            handler.resolve(gd, entry, choose);

            assertThat(lastPick(1).validIndices()).containsExactly(0, 2);
            verify(gameQueryService, never()).isCardBlockedFromEnteringFromZone(any(), any(), any());
        }

        @Test
        @DisplayName("A card that can't enter the battlefield from a hand isn't offered where the choice is put there")
        void cardsBarredFromEnteringAreNotOffered() {
            ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInYourHand(null), 1, "a card").pickingInHand();
            entry.insertEffectsToResolve(0, List.of(choose,
                    new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))));
            entry.setResolvingEffectIndex(0);
            candidates(choose, List.of(inHand(land), inHand(creature)), 1);
            when(gameQueryService.isCardBlockedFromEnteringFromZone(eq(gd), any(Card.class), eq(Zone.HAND)))
                    .thenAnswer(call -> call.getArgument(1) == land);

            handler.resolve(gd, entry, choose);

            assertThat(lastPick(1).validIndices()).containsExactly(2);
        }

        @Test
        @DisplayName("Whether a card put face down can enter is judged by the face-down object")
        void cardsPutFaceDownAreJudgedFaceDown() {
            ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInYourHand(null), 1, "a card").pickingInHand();
            entry.insertEffectsToResolve(0, List.of(choose,
                    new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)).cloaked()));
            entry.setResolvingEffectIndex(0);
            candidates(choose, List.of(inHand(land), inHand(creature)), 1);
            when(gameQueryService.isManifestBlockedFromZone(eq(gd), any(Card.class), eq(Zone.HAND)))
                    .thenAnswer(call -> call.getArgument(1) == creature);

            handler.resolve(gd, entry, choose);

            assertThat(lastPick(1).validIndices()).containsExactly(0);
        }

        @Test
        @DisplayName("An exiled card that can't enter under the chooser's control isn't offered where the choice is put there (CR 303.4g, 400.4a)")
        void exiledCardsThatStayInExileAreNotOffered() {
            Card aura = card("Aura");
            ChooseCardEffect choose = ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.EXILE), "one of them")
                    .by(Subjects.triggeringPlayer());
            PutCardsOntoBattlefieldEffect put = new PutCardsOntoBattlefieldEffect(
                    Subjects.cardsThisWay(StepKind.CHOOSE)).underControlOf(Subjects.triggeringPlayer());
            entry.insertEffectsToResolve(0, List.of(choose, put));
            entry.setResolvingEffectIndex(0);
            candidates(choose, List.of(new LocatedCard(aura, Zone.EXILE, otherId),
                    new LocatedCard(spell, Zone.EXILE, otherId), new LocatedCard(creature, Zone.EXILE, otherId)), 1);
            when(subjectResolutionService.player(gd, entry, choose, choose.chooser())).thenReturn(activeId);
            when(subjectResolutionService.player(gd, entry, put, put.controller())).thenReturn(activeId);
            when(gameQueryService.cantEnterFaceUp(any(Card.class))).thenAnswer(call -> call.getArgument(0) == spell);
            when(auraAttachmentService.hasNothingToEnchant(eq(gd), any(Card.class), eq(activeId)))
                    .thenAnswer(call -> call.getArgument(1) == aura);

            handler.resolve(gd, entry, choose);

            verify(playerInputService).beginMultiGraveyardChoice(gd, activeId, List.of(creature), 1, 1,
                    "Choose one of them.");
        }

        @Test
        @DisplayName("Picking one at a time ends with the last card that may be picked")
        void pickingEndsWithTheMostCards() {
            ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInYourHand(null), 1, "a card")
                    .pickingInHand();
            candidates(choose, List.of(inHand(land), inHand(spell)), 1);

            handler.resolve(gd, entry, choose);
            handler.completeCards(gd, entry, null, choose, List.of(land));
            handler.resolve(gd, entry, choose);

            verify(interactionHandlerRegistry).begin(any(), any());
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(land.getId());
        }
    }

    @Nested
    @DisplayName("Each player choosing among their own cards")
    class EachChooses {

        private final ChooseCardEffect returnUpToTwo = ChooseCardEffect.upTo(
                Subjects.cardsInGraveyards(Subjects.eachPlayer(), null), 2, "cards to return")
                .eachChooses(Subjects.eachPlayer());

        private void candidates(ChooseCardEffect choose, List<LocatedCard> cards) {
            candidates(choose, cards, 2);
        }

        private void candidates(ChooseCardEffect choose, List<LocatedCard> cards, int count) {
            when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(choose.cards())))
                    .thenReturn(cards);
            when(subjectResolutionService.players(eq(gd), eq(entry), any(CardEffect.class), eq(choose.chooser())))
                    .thenReturn(List.of(activeId, otherId));
            when(amountEvaluationService.evaluate(eq(gd), eq(choose.count()), any())).thenReturn(count);
        }

        @Test
        @DisplayName("A player's Aura with nothing to enchant under that player's control isn't offered to them (CR 303.4g)")
        void aPlayersAuraWithNothingToEnchantIsNotOffered() {
            ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInHands(Subjects.eachPlayer(), null), 1, "a card")
                    .eachChooses(Subjects.eachPlayer());
            entry.insertEffectsToResolve(0, List.of(choose, new PutCardsOntoBattlefieldEffect(
                    Subjects.cardsThisWay(StepKind.CHOOSE)).underControlOf(Subjects.itsChooser())));
            entry.setResolvingEffectIndex(0);
            Card aura = card("Aura");
            Card creature = card("Creature");
            candidates(choose, List.of(new LocatedCard(aura, Zone.HAND, otherId),
                    new LocatedCard(creature, Zone.HAND, otherId)), 1);
            when(auraAttachmentService.hasNothingToEnchant(eq(gd), any(Card.class), eq(otherId)))
                    .thenAnswer(call -> call.getArgument(1) == aura);

            handler.resolve(gd, entry, choose);

            verify(playerInputService).beginMultiGraveyardChoice(gd, otherId, List.of(creature), 1, 0,
                    "You may choose a card.");
        }

        @Test
        @DisplayName("A card one player chooses for another to put onto the battlefield is offered though it can't enter")
        void aCardChosenForAnotherPlayersPutIsOfferedThoughItCannotEnter() {
            ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInGraveyards(Subjects.eachOpponent(), null), 1,
                    "a card").eachChooses(Subjects.eachOpponent());
            entry.insertEffectsToResolve(0, List.of(choose, new PutCardsOntoBattlefieldEffect(
                    Subjects.cardsThisWay(StepKind.CHOOSE)).underControlOf(Subjects.you())));
            entry.setResolvingEffectIndex(0);
            Card barred = card("Barred");
            candidates(choose, List.of(new LocatedCard(barred, Zone.GRAVEYARD, activeId)), 1);
            when(subjectResolutionService.player(eq(gd), eq(entry), any(CardEffect.class), eq(Subjects.you())))
                    .thenReturn(entry.getControllerId());

            handler.resolve(gd, entry, choose);

            verify(playerInputService).beginMultiGraveyardChoice(gd, activeId, List.of(barred), 1, 0,
                    "You may choose a card.");
            verify(gameQueryService, never()).isCardBlockedFromEnteringFromZone(any(), any(), any());
        }

        @Test
        @DisplayName("Asks each player in turn about their own cards only, then records all they chose as one step")
        void asksEachPlayerAboutTheirOwnCardsThenRecordsAll() {
            Card activeFirst = card("Active First");
            Card activeSecond = card("Active Second");
            Card otherCard = card("Other Card");
            candidates(returnUpToTwo, List.of(
                    new LocatedCard(activeFirst, Zone.GRAVEYARD, activeId),
                    new LocatedCard(activeSecond, Zone.GRAVEYARD, activeId),
                    new LocatedCard(otherCard, Zone.GRAVEYARD, otherId)));

            handler.resolve(gd, entry, returnUpToTwo);

            verify(playerInputService).beginMultiGraveyardChoice(gd, activeId, List.of(activeFirst, activeSecond),
                    2, 0, "Choose up to 2: cards to return.");
            assertThat(entry.cardPicks(-1).open()).isTrue();

            answer(List.of(activeSecond.getId()));
            handler.resolve(gd, entry, returnUpToTwo);

            verify(playerInputService).beginMultiGraveyardChoice(gd, otherId, List.of(otherCard),
                    1, 0, "You may choose cards to return.");

            answer(List.of(otherCard.getId()));
            handler.resolve(gd, entry, returnUpToTwo);

            assertThat(entry.cardPicks(-1)).isNull();
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(activeSecond.getId(), otherCard.getId());
        }

        @Test
        @DisplayName("A player with none of the cards is skipped")
        void skipsAPlayerWithNoCards() {
            Card otherCard = card("Other Card");
            candidates(returnUpToTwo, List.of(new LocatedCard(otherCard, Zone.GRAVEYARD, otherId)));

            handler.resolve(gd, entry, returnUpToTwo);

            verify(playerInputService).beginMultiGraveyardChoice(gd, otherId, List.of(otherCard),
                    1, 0, "You may choose cards to return.");
            verify(playerInputService, never()).beginMultiGraveyardChoice(eq(gd), eq(activeId), any(), anyInt(),
                    anyInt(), anyString());
        }

        @Test
        @DisplayName("A player whose required choice leaves no option chooses unasked")
        void requiredChoiceOfALoneCardIsMadeUnasked() {
            ChooseCardEffect exileOne = ChooseCardEffect.exactly(
                    Subjects.cardsInGraveyards(Subjects.eachPlayer(), null), new Fixed(1), "a card to exile")
                    .eachChooses(Subjects.eachPlayer());
            Card activeCard = card("Active Card");
            Card otherCard = card("Other Card");
            candidates(exileOne, List.of(
                    new LocatedCard(activeCard, Zone.GRAVEYARD, activeId),
                    new LocatedCard(otherCard, Zone.GRAVEYARD, otherId)), 1);

            handler.resolve(gd, entry, exileOne);

            verify(playerInputService, never()).beginMultiGraveyardChoice(any(), any(), any(), anyInt(), anyInt(),
                    anyString());
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(activeCard.getId(), otherCard.getId());
        }

        @Test
        @DisplayName("A hand choice names no card in the log, and each choice is its owner's")
        void hiddenChoiceNamesNoCard() {
            ChooseCardEffect discardAny = ChooseCardEffect.upTo(
                    Subjects.cardsInHands(Subjects.eachPlayer(), null), Integer.MAX_VALUE, "cards to discard")
                    .eachChooses(Subjects.eachPlayer());
            Card activeCard = card("Active Card");
            candidates(discardAny, List.of(new LocatedCard(activeCard, Zone.HAND, activeId)));

            handler.resolve(gd, entry, discardAny);
            verify(playerInputService).beginMultiGraveyardChoice(gd, activeId, List.of(activeCard),
                    1, 0, "You may choose cards to discard.");

            answer(List.of(activeCard.getId()));
            handler.resolve(gd, entry, discardAny);

            verify(gameLogService).append(eq(gd), any());
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(activeCard.getId());
        }
    }

    @Nested
    @DisplayName("Each player choosing a different one among all the cards")
    class EachChoosesADifferentOne {

        private final ChooseCardEffect chooseOne = ChooseCardEffect.oneOf(
                        Subjects.cardsInYourGraveyard(null), "a card that hasn't been chosen")
                .eachChoosesADifferentOne(Subjects.eachPlayer())
                .startingWith(ChoosePermanentsEffect.FirstChooser.NEXT_OPPONENT);

        private void candidates(List<LocatedCard> cards) {
            gd.orderedPlayerIds.clear();
            gd.orderedPlayerIds.addAll(List.of(activeId, otherId));
            when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class),
                    eq(chooseOne.cards()))).thenReturn(cards);
            when(subjectResolutionService.players(eq(gd), eq(entry), any(CardEffect.class),
                    eq(chooseOne.chooser()))).thenReturn(List.of(activeId, otherId));
            when(amountEvaluationService.evaluate(eq(gd), eq(chooseOne.count()), any())).thenReturn(1);
        }

        @Test
        @DisplayName("Starts with the player after the controller, offers a later chooser only the cards not yet"
                + " chosen, and records all as one step")
        void laterChooserIsOfferedOnlyTheCardsNotYetChosen() {
            Card first = card("First");
            Card second = card("Second");
            Card third = card("Third");
            candidates(List.of(
                    new LocatedCard(first, Zone.GRAVEYARD, otherId),
                    new LocatedCard(second, Zone.GRAVEYARD, otherId),
                    new LocatedCard(third, Zone.GRAVEYARD, otherId)));

            handler.resolve(gd, entry, chooseOne);

            verify(playerInputService).beginMultiGraveyardChoice(gd, activeId, List.of(first, second, third),
                    1, 1, "Choose a card that hasn't been chosen.");

            answer(List.of(second.getId()));
            handler.resolve(gd, entry, chooseOne);

            verify(playerInputService).beginMultiGraveyardChoice(gd, otherId, List.of(first, third),
                    1, 1, "Choose a card that hasn't been chosen.");

            answer(List.of(third.getId()));
            handler.resolve(gd, entry, chooseOne);

            assertThat(entry.cardPicks(-1)).isNull();
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactlyInAnyOrder(second.getId(), third.getId());
        }

        @Test
        @DisplayName("With fewer cards than choosers, a later chooser chooses none")
        void laterChooserWithNothingLeftChoosesNone() {
            Card only = card("Only");
            candidates(List.of(new LocatedCard(only, Zone.GRAVEYARD, otherId)));

            handler.resolve(gd, entry, chooseOne);

            verify(playerInputService, never()).beginMultiGraveyardChoice(any(), any(), any(), anyInt(), anyInt(),
                    anyString());
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(only.getId());
        }

        @Test
        @DisplayName("Players choose among each other's cards only in a zone all may see")
        void hiddenCardsAreNoSharedPool() {
            assertThatThrownBy(() -> ChooseCardEffect.oneOf(Subjects.cardsInHands(Subjects.eachPlayer(), null),
                    "a card").eachChoosesADifferentOne(Subjects.eachOpponent()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    @DisplayName("Each player's choice is no random one")
    void eachPlayersChoiceNeedsChoosers() {
        assertThatThrownBy(() -> new ChooseCardEffect(Subjects.cardsInHands(Subjects.eachPlayer(), null), "cards",
                false, new Fixed(1), false, List.of(), null, false, false,
                new ChooseCardEffect.Choosers(false, ChoosePermanentsEffect.FirstChooser.ACTIVE_PLAYER), null,
                false, 0, null, false, ChooseCardEffect.Asking.IN_A_LIST, false, false, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Nested
    @DisplayName("A choice with a total power cap")
    class TotalPowerCap {

        private final ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInYourGraveyard(null),
                Integer.MAX_VALUE, "creature cards").withTotalPowerAtMost(new Fixed(4));

        @Test
        @DisplayName("Asks with the cap worked out as the step resolves, then records what was chosen")
        void asksWithTheCapWorkedOutAsItResolves() {
            Card first = card("First");
            Card second = card("Second");
            when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(choose.cards())))
                    .thenReturn(List.of(new LocatedCard(first, Zone.GRAVEYARD, otherId),
                            new LocatedCard(second, Zone.GRAVEYARD, otherId)));
            when(subjectResolutionService.player(gd, entry, choose, choose.chooser())).thenReturn(otherId);
            when(amountEvaluationService.evaluate(eq(gd), eq(choose.count()), any())).thenReturn(Integer.MAX_VALUE);
            when(amountEvaluationService.evaluate(eq(gd), eq(choose.totalAtMost().max()), any())).thenReturn(4);

            handler.resolve(gd, entry, choose);

            verify(playerInputService).beginMultiGraveyardChoiceWithMaximumPower(gd, otherId, List.of(first, second),
                    2, 0, 4, "Choose up to 2: creature cards with total power 4 or less.");
            verify(playerInputService, never()).beginMultiGraveyardChoice(any(), any(), any(), anyInt(), anyInt(),
                    anyString());

            answer(List.of(second.getId()));
            handler.resolve(gd, entry, choose);

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(second.getId());
        }

        @Test
        @DisplayName("A total mana value cap offers no card over it on its own and holds the answer to it")
        void totalManaValueCapOffersOnlyCardsWithinIt() {
            ChooseCardEffect capped = ChooseCardEffect.upTo(Subjects.cardsInYourGraveyard(null), 2, "creature cards")
                    .withTotalManaValueAtMost(new Fixed(4));
            Card three = card("Three");
            three.setManaCost("{3}");
            Card five = card("Five");
            five.setManaCost("{5}");
            when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(capped.cards())))
                    .thenReturn(List.of(new LocatedCard(three, Zone.GRAVEYARD, otherId),
                            new LocatedCard(five, Zone.GRAVEYARD, otherId)));
            when(subjectResolutionService.player(gd, entry, capped, capped.chooser())).thenReturn(otherId);
            when(amountEvaluationService.evaluate(eq(gd), eq(capped.count()), any())).thenReturn(2);
            when(amountEvaluationService.evaluate(eq(gd), eq(new Fixed(4)), any())).thenReturn(4);

            handler.resolve(gd, entry, capped);

            verify(playerInputService).beginMultiGraveyardChoiceWithMaximumManaValue(gd, otherId, List.of(three),
                    1, 0, 4, "You may choose creature cards with total mana value 4 or less.");
        }

        @Test
        @DisplayName("Only one player's single choice has a total power cap")
        void onlyOnePlayersSingleChoiceHasACap() {
            assertThatThrownBy(() -> ChooseCardEffect.atRandom(Subjects.cardsInYourGraveyard(null), "a card")
                    .withTotalPowerAtMost(new Fixed(4)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("A choice with a fewest number of card types among the chosen cards")
    class CardTypesAmongThem {

        private final ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInYourGraveyard(null),
                Integer.MAX_VALUE, "cards").withCardTypesAmongThemAtLeast(2);

        private Card typed(String name, CardType type) {
            Card card = card(name);
            card.setType(type);
            return card;
        }

        private void candidates(List<Card> cards) {
            when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(choose.cards())))
                    .thenReturn(cards.stream().map(c -> new LocatedCard(c, Zone.GRAVEYARD, otherId)).toList());
            when(subjectResolutionService.player(gd, entry, choose, choose.chooser())).thenReturn(otherId);
            when(amountEvaluationService.evaluate(eq(gd), eq(choose.count()), any())).thenReturn(Integer.MAX_VALUE);
        }

        @Test
        @DisplayName("An answer with too few card types among them is asked again; one with enough is recorded")
        void asksAgainAfterAnAnswerWithTooFewCardTypes() {
            Card land = typed("Land", CardType.LAND);
            Card otherLand = typed("Other Land", CardType.LAND);
            Card creature = typed("Creature", CardType.CREATURE);
            candidates(List.of(land, otherLand, creature));

            handler.resolve(gd, entry, choose);
            answer(List.of(land.getId(), otherLand.getId()));
            handler.resolve(gd, entry, choose);

            verify(playerInputService, org.mockito.Mockito.times(2)).beginMultiGraveyardChoice(gd, otherId,
                    List.of(land, otherLand, creature), 3, 0, "Choose up to 3: cards.");
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds()).isEmpty();

            answer(List.of(land.getId(), creature.getId()));
            handler.resolve(gd, entry, choose);

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(land.getId(), creature.getId());
        }

        @Test
        @DisplayName("Asks nothing when all the cards offered have too few card types among them")
        void asksNothingWhenNoChoiceCouldHaveEnoughTypes() {
            Card land = typed("Land", CardType.LAND);
            Card otherLand = typed("Other Land", CardType.LAND);
            candidates(List.of(land, otherLand));

            handler.resolve(gd, entry, choose);

            verify(playerInputService, never()).beginMultiGraveyardChoice(any(), any(), any(), anyInt(), anyInt(),
                    anyString());
        }

        @Test
        @DisplayName("Only one player's single choice of up to a number of cards has a card types minimum")
        void onlyAnUpToChoiceHasACardTypesMinimum() {
            assertThatThrownBy(() -> ChooseCardEffect.oneOf(Subjects.cardsInYourGraveyard(null), "a card")
                    .withCardTypesAmongThemAtLeast(4))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    @DisplayName("\"Chooses two of those cards\" is asked even when there is only one card to choose")
    void announcedChoiceOfTwoIsAskedAboutOneCard() {
        ChooseCardEffect choose = ChooseCardEffect.announced(Subjects.revealedThisWay(), 2, "two of the cards");
        Card only = card("Only");
        when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(choose.cards())))
                .thenReturn(List.of(new LocatedCard(only, Zone.LIBRARY, otherId)));
        when(subjectResolutionService.player(gd, entry, choose, choose.chooser())).thenReturn(otherId);
        when(amountEvaluationService.evaluate(eq(gd), eq(choose.count()), any())).thenReturn(2);

        handler.resolve(gd, entry, choose);

        verify(playerInputService).beginMultiGraveyardChoice(gd, otherId, List.of(only), 1, 1,
                "Choose two of the cards.");
    }

    @Test
    @DisplayName("A choice joining the one before it is recorded with the cards that one chose, also when it finds none")
    void joiningChoiceKeepsTheEarlierCards() {
        UUID earlier = UUID.randomUUID();
        entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(earlier), List.of(otherId)));
        ChooseCardEffect joining = ChooseCardEffect.oneOf(Subjects.cardsInYourGraveyard(null), "a card")
                .joiningEarlierChoice();
        Card second = card("Second");
        when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(joining.cards())))
                .thenReturn(List.of()).thenReturn(List.of(new LocatedCard(second, Zone.GRAVEYARD, otherId)));
        when(subjectResolutionService.player(gd, entry, joining, joining.chooser())).thenReturn(otherId);
        when(amountEvaluationService.evaluate(eq(gd), eq(joining.count()), any())).thenReturn(1);

        handler.resolve(gd, entry, joining);
        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds()).containsExactly(earlier);

        handler.resolve(gd, entry, joining);
        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                .containsExactly(earlier, second.getId());
    }

    @Test
    @DisplayName("Two cards that can't stand for different card types are no choice of one of each: asked again")
    void sameCardTypeIsAskedAgain() {
        ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInYourGraveyard(null), 16, "cards")
                .withDifferentCardTypes();
        Card first = card("First");
        Card alike = card("Alike");
        Card other = card("Other");
        when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(choose.cards())))
                .thenReturn(List.of(new LocatedCard(first, Zone.GRAVEYARD, otherId),
                        new LocatedCard(alike, Zone.GRAVEYARD, otherId), new LocatedCard(other, Zone.GRAVEYARD, otherId)));
        when(subjectResolutionService.player(gd, entry, choose, choose.chooser())).thenReturn(otherId);
        when(amountEvaluationService.evaluate(eq(gd), eq(choose.count()), any())).thenReturn(16);
        when(gameQueryService.canAssignDistinctCardTypes(eq(gd), any(), any())).thenAnswer(invocation ->
                !invocation.<List<Card>>getArgument(1).containsAll(List.of(first, alike)));

        handler.resolve(gd, entry, choose);
        answer(List.of(first.getId(), alike.getId()));
        handler.resolve(gd, entry, choose);

        verify(playerInputService, org.mockito.Mockito.times(2)).beginMultiGraveyardChoice(gd, otherId,
                List.of(first, alike, other), 2, 0, "Choose up to 2: cards.");

        answer(List.of(alike.getId(), other.getId()));
        handler.resolve(gd, entry, choose);

        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                .containsExactly(alike.getId(), other.getId());
    }

    @Test
    @DisplayName("Two cards with the same mana value are no choice of cards with different mana values: asked again")
    void sameManaValueIsAskedAgain() {
        ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsInYourGraveyard(null), Integer.MAX_VALUE, "cards")
                .withDifferentManaValues();
        Card one = card("One");
        one.setManaCost("{1}");
        Card green = card("Green");
        green.setManaCost("{G}");
        Card two = card("Two");
        two.setManaCost("{2}");
        when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(choose.cards())))
                .thenReturn(List.of(new LocatedCard(one, Zone.GRAVEYARD, otherId),
                        new LocatedCard(green, Zone.GRAVEYARD, otherId), new LocatedCard(two, Zone.GRAVEYARD, otherId)));
        when(subjectResolutionService.player(gd, entry, choose, choose.chooser())).thenReturn(otherId);
        when(amountEvaluationService.evaluate(eq(gd), eq(choose.count()), any())).thenReturn(Integer.MAX_VALUE);

        handler.resolve(gd, entry, choose);
        answer(List.of(one.getId(), green.getId()));
        handler.resolve(gd, entry, choose);

        verify(playerInputService, org.mockito.Mockito.times(2)).beginMultiGraveyardChoice(gd, otherId,
                List.of(one, green, two), 2, 0, "Choose up to 2: cards.");

        answer(List.of(green.getId(), two.getId()));
        handler.resolve(gd, entry, choose);

        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                .containsExactly(green.getId(), two.getId());
    }

    @Nested
    @DisplayName("A choice of exactly a number of cards with different names")
    class DifferentNames {

        private final ChooseCardEffect choose = ChooseCardEffect.exactly(Subjects.revealedThisWay(), 2, "cards")
                .withDifferentNames();

        private void candidates(List<Card> cards) {
            when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(choose.cards())))
                    .thenReturn(cards.stream().map(c -> new LocatedCard(c, Zone.LIBRARY, otherId)).toList());
            when(subjectResolutionService.player(gd, entry, choose, choose.chooser())).thenReturn(otherId);
            when(amountEvaluationService.evaluate(eq(gd), eq(choose.count()), any())).thenReturn(2);
        }

        @Test
        @DisplayName("An answer naming one card name twice is asked again; one with different names is recorded")
        void asksAgainAfterARepeatedName() {
            Card bear = card("Bear");
            Card otherBear = card("Bear");
            Card elf = card("Elf");
            candidates(List.of(bear, otherBear, elf));

            handler.resolve(gd, entry, choose);
            answer(List.of(bear.getId(), otherBear.getId()));
            handler.resolve(gd, entry, choose);

            verify(playerInputService, org.mockito.Mockito.times(2)).beginMultiGraveyardChoice(gd, otherId,
                    List.of(bear, otherBear, elf), 2, 2, "Choose cards.");

            answer(List.of(otherBear.getId(), elf.getId()));
            handler.resolve(gd, entry, choose);

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(otherBear.getId(), elf.getId());
        }

        @Test
        @DisplayName("Chooses none when fewer names than the number wanted are among the cards offered")
        void choosesNoneWithTooFewNames() {
            Card bear = card("Bear");
            Card otherBear = card("Bear");
            candidates(List.of(bear, otherBear));

            handler.resolve(gd, entry, choose);

            verify(playerInputService, never()).beginMultiGraveyardChoice(any(), any(), any(), anyInt(), anyInt(),
                    anyString());
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds()).isEmpty();
        }

        @Test
        @DisplayName("Only one player's single choice has different names")
        void onlyOnePlayersSingleChoiceHasDifferentNames() {
            assertThatThrownBy(() -> ChooseCardEffect.atRandom(Subjects.cardsInYourGraveyard(null), "a card")
                    .withDifferentNames())
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    @DisplayName("Reveals a chosen card from outside the game as an outside-the-game reveal")
    void revealsOutsideTheGameCard() {
        ChooseCardEffect choose = ChooseCardEffect.upTo(Subjects.cardsOutsideTheGame(Subjects.you(), null), 1,
                "a card").revealing();
        Card outside = card("Outside");
        when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(choose.cards())))
                .thenReturn(List.of(new LocatedCard(outside, Zone.OUTSIDE_GAME, otherId)));
        when(subjectResolutionService.player(gd, entry, choose, choose.chooser())).thenReturn(otherId);
        answer(List.of(outside.getId()));

        handler.resolve(gd, entry, choose);

        verify(cardRevealService).revealToAllPlayers(gd, otherId,
                com.github.laxika.magicalvibes.model.event.GameEventFact.RevealZone.OUTSIDE_GAME, List.of(outside));
    }

    @Nested
    @DisplayName("A secret choice")
    class SecretChoice {

        private final ChooseCardEffect choose = ChooseCardEffect.oneOf(Subjects.cardsInYourGraveyard(null),
                "a card in your graveyard").secretly();

        @Test
        @DisplayName("Records the chosen graveyard card and logs the choice without naming it")
        void logsTheChoiceWithoutNamingTheCard() {
            Card bear = card("Bear");
            Card forest = card("Forest");
            when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(choose.cards())))
                    .thenReturn(List.of(new LocatedCard(bear, Zone.GRAVEYARD, otherId),
                            new LocatedCard(forest, Zone.GRAVEYARD, otherId)));
            when(subjectResolutionService.player(gd, entry, choose, choose.chooser())).thenReturn(otherId);
            answer(List.of(bear.getId()));

            handler.resolve(gd, entry, choose);

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(bear.getId());
            ArgumentCaptor<GameLogEntry> line = ArgumentCaptor.forClass(GameLogEntry.class);
            verify(gameLogService).append(eq(gd), line.capture());
            assertThat(line.getValue().plainText()).isEqualTo("Player2 secretly chooses a card.");
        }

        @Test
        @DisplayName("Logs nothing when no card is chosen")
        void logsNothingWhenNoneIsChosen() {
            when(subjectResolutionService.locatedCards(eq(gd), eq(entry), any(CardEffect.class), eq(choose.cards())))
                    .thenReturn(List.of());
            when(subjectResolutionService.player(gd, entry, choose, choose.chooser())).thenReturn(otherId);

            handler.resolve(gd, entry, choose);

            verify(gameLogService, never()).append(any(), any());
        }

        @Test
        @DisplayName("Only one player's choice that reveals nothing is secret")
        void onlyOnePlayersUnrevealedChoiceIsSecret() {
            assertThatThrownBy(() -> ChooseCardEffect.atRandom(Subjects.cardsInYourGraveyard(null), "a card")
                    .secretly()).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> ChooseCardEffect.upTo(Subjects.cardsInYourHand(null), 1, "a card").revealing()
                    .secretly()).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> ChooseCardEffect.oneOf(Subjects.cardsInYourGraveyard(null), "a card")
                    .eachChooses(Subjects.eachPlayer()).secretly()).isInstanceOf(IllegalArgumentException.class);
        }
    }
}
