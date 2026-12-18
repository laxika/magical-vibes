package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardTargetOperationState;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.BattlefieldAndGraveyardCardChoosingEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MultiGraveyardChoiceAiStrategyTest {

    private final MultiGraveyardChoiceAiStrategy strategy = new MultiGraveyardChoiceAiStrategy();

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private AiGameActions gameActions;

    private GameData gameData;
    private UUID aiPlayerId;

    @BeforeEach
    void setUp() {
        aiPlayerId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test", aiPlayerId, "AI");
        gameData.graveyardTargetOperation.effects = new ArrayList<>(
                List.of(new UpToOneFromEachZone()));
    }

    /** A mixed-zone choice of up to one permanent and up to one graveyard card. */
    private record UpToOneFromEachZone() implements BattlefieldAndGraveyardCardChoosingEffect {

        @Override
        public int mixedZoneMaxTargets() {
            return 2;
        }

        @Override
        public int mixedZoneMaxBattlefieldTargets() {
            return 1;
        }

        @Override
        public int mixedZoneMaxGraveyardTargets() {
            return 1;
        }
    }

    @Test
    @DisplayName("Mixed-zone choice skips battlefield cards beyond the zone maximum")
    void mixedZoneChoiceSkipsExtraBattlefieldCards() throws Exception {
        Card firstBattlefieldCard = new Card();
        Card secondBattlefieldCard = new Card();
        Card graveyardCard = new Card();
        when(gameQueryService.findCardInGraveyardById(any(), any()))
                .thenAnswer(invocation -> graveyardCard.getId().equals(invocation.getArgument(1))
                        ? graveyardCard : null);

        strategy.answer(choice(List.of(firstBattlefieldCard, secondBattlefieldCard, graveyardCard)), context());

        assertChosen(firstBattlefieldCard.getId(), graveyardCard.getId());
    }

    @Test
    @DisplayName("Mixed-zone choice skips graveyard cards beyond the zone maximum")
    void mixedZoneChoiceSkipsExtraGraveyardCards() throws Exception {
        Card firstGraveyardCard = new Card();
        Card secondGraveyardCard = new Card();
        Card battlefieldCard = new Card();
        when(gameQueryService.findCardInGraveyardById(any(), any()))
                .thenAnswer(invocation -> {
                    UUID cardId = invocation.getArgument(1);
                    if (firstGraveyardCard.getId().equals(cardId)) {
                        return firstGraveyardCard;
                    }
                    if (secondGraveyardCard.getId().equals(cardId)) {
                        return secondGraveyardCard;
                    }
                    return null;
                });

        strategy.answer(choice(List.of(firstGraveyardCard, secondGraveyardCard, battlefieldCard)), context());

        assertChosen(firstGraveyardCard.getId(), battlefieldCard.getId());
    }

    @Test
    @DisplayName("Choice does not exceed its maximum total mana value")
    void choiceDoesNotExceedMaximumTotalManaValue() throws Exception {
        Card sixManaCard = cardWithManaValue(6);
        Card threeManaCard = cardWithManaValue(3);
        gameData.graveyardTargetOperation.effects = new ArrayList<>();

        strategy.answer(choiceWithMaximumManaValue(List.of(sixManaCard, threeManaCard), 6), context());

        assertChosen(sixManaCard.getId());
    }

    @Test
    @DisplayName("Choice considers later cards that fit its maximum total mana value")
    void choiceConsidersLaterCardsWithinMaximumTotalManaValue() throws Exception {
        Card fourManaCard = cardWithManaValue(4);
        Card threeManaCard = cardWithManaValue(3);
        Card twoManaCard = cardWithManaValue(2);
        gameData.graveyardTargetOperation.effects = new ArrayList<>();

        strategy.answer(
                choiceWithMaximumManaValue(List.of(fourManaCard, threeManaCard, twoManaCard), 6),
                context());

        assertChosen(fourManaCard.getId(), twoManaCard.getId());
    }

    @Test
    @DisplayName("The AI's own choice among another player's revealed hand takes the highest mana value")
    void revealedHandChoiceTakesMostValuable() throws Exception {
        Card cheap = cardWithManaValue(1);
        Card expensive = cardWithManaValue(5);
        gameData.playerHands.put(UUID.randomUUID(), new ArrayList<>(List.of(cheap, expensive)));
        resolvingCardChoiceOf(aiPlayerId);

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(cheap, expensive), 1, "Choose a card.", 1), context());

        assertChosen(expensive.getId());
    }

    @Test
    @DisplayName("Exiling graveyard cards to pay a free cast's additional cost, the AI gives up its least valuable cards")
    void freeCastGraveyardExileGivesUpLeastValuable() throws Exception {
        Card expensive = cardWithManaValue(5);
        Card cheap = cardWithManaValue(1);
        Card middling = cardWithManaValue(3);
        gameData.graveyardTargetOperation.effects = new ArrayList<>();
        gameData.graveyardTargetOperation.freeCastGraveyardExile =
                new GraveyardTargetOperationState.FreeCastGraveyardExileContext(new StackEntry(
                        StackEntryType.CREATURE_SPELL, new Card(), aiPlayerId, "Spell", List.of(), (UUID) null,
                        (UUID) null), 2, false);

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(expensive, cheap, middling), 2, "Choose two cards.", 2), context());

        assertChosen(cheap.getId(), middling.getId());
    }

    @Test
    @DisplayName("Paying a cast's additional cost with cards, the AI gives up as few as it must, the least valuable")
    void castCostCardsGivesUpTheFewestLeastValuable() throws Exception {
        Card expensive = cardWithManaValue(5);
        Card cheap = cardWithManaValue(1);
        Card middling = cardWithManaValue(3);
        gameData.graveyardTargetOperation.effects = new ArrayList<>();
        gameData.graveyardTargetOperation.castCostCards = new GraveyardTargetOperationState.CastCostCards(null,
                CostKey.additional(0), CastStep.COSTS, Zone.GRAVEYARD);

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(expensive, cheap, middling), 3, "Choose at least one card.", 1), context());

        assertChosen(cheap.getId());
    }

    @Test
    @DisplayName("Collecting evidence, the AI exiles its cheapest cards reaching the total, dropping any it doesn't need")
    void evidenceReachesItsTotalWithTheCheapestCards() throws Exception {
        Card five = cardWithManaValue(5);
        Card one = cardWithManaValue(1);
        Card three = cardWithManaValue(3);
        Card two = cardWithManaValue(2);
        gameData.graveyardTargetOperation.effects = new ArrayList<>();
        gameData.graveyardTargetOperation.castCostCards = new GraveyardTargetOperationState.CastCostCards(null,
                CostKey.additional(0), CastStep.COSTS, Zone.GRAVEYARD);

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(aiPlayerId, List.of(five, one, three, two), 4,
                "Collect evidence 4.", 1, 4, null, null), context());

        assertChosen(two.getId(), three.getId());
    }

    @Test
    @DisplayName("The AI's own choice among its graveyard takes the highest mana value")
    void ownGraveyardChoiceTakesMostValuable() throws Exception {
        Card cheap = cardWithManaValue(1);
        Card expensive = cardWithManaValue(5);
        gameData.playerGraveyards.put(aiPlayerId, new ArrayList<>(List.of(cheap, expensive)));
        resolvingCardChoiceOf(aiPlayerId);

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(cheap, expensive), 1, "Choose a card.", 1), context());

        assertChosen(expensive.getId());
    }

    @Test
    @DisplayName("Choosing among its own hand on another player's effect, the AI keeps its most valuable cards")
    void ownHandChoiceKeepsMostValuable() throws Exception {
        Card cheap = cardWithManaValue(1);
        Card expensive = cardWithManaValue(5);
        gameData.playerHands.put(aiPlayerId, new ArrayList<>(List.of(cheap, expensive)));
        resolvingCardChoiceOf(UUID.randomUUID());

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(cheap, expensive), 1, "Choose up to 1: cards to keep.", 0), context());

        assertChosen(expensive.getId());
    }

    @Test
    @DisplayName("Choosing among its own hand for the next step to discard, the AI gives up its least valuable cards")
    void ownHandChoiceForDiscardGivesUpLeastValuable() throws Exception {
        Card cheap = cardWithManaValue(1);
        Card expensive = cardWithManaValue(5);
        gameData.playerHands.put(aiPlayerId, new ArrayList<>(List.of(expensive, cheap)));
        resolvingCardChoiceOf(UUID.randomUUID());
        gameData.pendingEffectResolutionEntry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(),
                UUID.randomUUID(), "Source", List.of(
                ChooseCardEffect.upTo(Subjects.cardsInHands(Subjects.eachPlayer(), null), 3, "cards to discard")
                        .eachChooses(Subjects.eachPlayer()),
                new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE))), (UUID) null, (UUID) null);
        gameData.pendingEffectResolutionEntry.setResolvingEffectIndex(0);

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(expensive, cheap), 1, "Choose up to 1: cards to discard.", 0), context());

        assertChosen(cheap.getId());
    }

    @Test
    @DisplayName("Choosing among its own hand for another player to cast from, the AI gives up its least valuable cards")
    void ownHandChoiceForAnotherPlayersCastGivesUpLeastValuable() throws Exception {
        Card cheap = cardWithManaValue(1);
        Card expensive = cardWithManaValue(5);
        gameData.playerHands.put(aiPlayerId, new ArrayList<>(List.of(expensive, cheap)));
        resolvingCardChoiceOf(UUID.randomUUID());
        gameData.pendingEffectResolutionEntry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(),
                UUID.randomUUID(), "Source", List.of(
                ChooseCardEffect.exactly(Subjects.cardsInHands(Subjects.targetPlayer(), null), 1, "cards")
                        .by(Subjects.targetPlayerDeclaredElsewhere()),
                RevealCardsFromHandEffect.cards(Subjects.targetPlayerDeclaredElsewhere(),
                        Subjects.cardsThisWay(StepKind.CHOOSE)).seenOnlyBy(Subjects.you()),
                CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.cardsThisWay(StepKind.CHOOSE))),
                (UUID) null, (UUID) null);
        gameData.pendingEffectResolutionEntry.setResolvingEffectIndex(0);

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(expensive, cheap), 1, "Choose cards.", 1), context());

        assertChosen(cheap.getId());
    }

    @Test
    @DisplayName("Choosing among its own hand for its own cast from among them, the AI takes its most valuable cards")
    void ownHandChoiceForOwnCastTakesMostValuable() throws Exception {
        Card cheap = cardWithManaValue(1);
        Card expensive = cardWithManaValue(5);
        gameData.playerHands.put(aiPlayerId, new ArrayList<>(List.of(cheap, expensive)));
        resolvingCardChoiceOf(aiPlayerId);
        gameData.pendingEffectResolutionEntry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(),
                aiPlayerId, "Source", List.of(
                ChooseCardEffect.upTo(Subjects.cardsInYourHand(null), 1, "cards"),
                CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.cardsThisWay(StepKind.CHOOSE))),
                (UUID) null, (UUID) null);
        gameData.pendingEffectResolutionEntry.setResolvingEffectIndex(0);

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(cheap, expensive), 1, "Choose up to 1: cards.", 0), context());

        assertChosen(expensive.getId());
    }

    @Test
    @DisplayName("A choice another player's effect tells the AI to make keeps the order offered")
    void anotherPlayersChoiceKeepsOfferedOrder() throws Exception {
        Card cheap = mock(Card.class);
        Card expensive = mock(Card.class);
        when(cheap.getId()).thenReturn(UUID.randomUUID());
        when(expensive.getId()).thenReturn(UUID.randomUUID());
        gameData.playerGraveyards.put(aiPlayerId, new ArrayList<>(List.of(cheap, expensive)));
        resolvingCardChoiceOf(UUID.randomUUID());

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(cheap, expensive), 1, "Choose a card.", 1), context());

        assertChosen(cheap.getId());
    }

    @Test
    @DisplayName("Takes at most one card from each graveyard when its source allows one per graveyard")
    void takesAtMostOneCardFromEachGraveyard() throws Exception {
        UUID opponentId = UUID.randomUUID();
        Card ownFirst = new Card();
        Card ownSecond = new Card();
        Card opponentFirst = new Card();
        Card opponentSecond = new Card();
        Card source = new Card();
        source.setMultiTargetConstraint(MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER);
        gameData.graveyardTargetOperation.card = source;
        gameData.graveyardTargetOperation.effects = new ArrayList<>();
        when(gameQueryService.findGraveyardOwnerById(any(), any()))
                .thenAnswer(invocation -> {
                    UUID cardId = invocation.getArgument(1);
                    return ownFirst.getId().equals(cardId) || ownSecond.getId().equals(cardId)
                            ? aiPlayerId : opponentId;
                });

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                        aiPlayerId, List.of(ownFirst, ownSecond, opponentFirst, opponentSecond), 4,
                        "Choose up to one target creature card in each graveyard."),
                context());

        assertChosen(ownFirst.getId(), opponentFirst.getId());
    }

    private void resolvingCardChoiceOf(UUID controllerId) {
        gameData.graveyardTargetOperation.effects = new ArrayList<>();
        gameData.graveyardTargetOperation.chooseCardResume = true;
        gameData.pendingEffectResolutionEntry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), controllerId,
                "Source", List.of(), (UUID) null, (UUID) null);
    }

    private PendingInteraction.MultiGraveyardChoice choice(List<Card> cards) {
        return new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, cards, 2, "Choose up to two cards.");
    }

    private PendingInteraction.MultiGraveyardChoice choiceWithMaximumManaValue(
            List<Card> cards,
            int maximumTotalManaValue) {
        return new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, cards, 2, "Choose up to two cards.", 0, maximumTotalManaValue);
    }

    private Card cardWithManaValue(int manaValue) {
        Card card = mock(Card.class);
        when(card.getId()).thenReturn(UUID.randomUUID());
        when(card.getManaValue()).thenReturn(manaValue);
        return card;
    }

    private AiInteractionContext context() {
        return new AiInteractionContext(
                gameData, gameData.id, aiPlayerId, gameQueryService, gameActions);
    }

    private void assertChosen(UUID... expectedIds) throws Exception {
        ArgumentCaptor<InteractionAnswer> captor = ArgumentCaptor.forClass(InteractionAnswer.class);
        verify(gameActions).answerInteraction(captor.capture());
        assertThat(captor.getValue()).isInstanceOf(InteractionAnswer.CardsChosen.class);
        assertThat(((InteractionAnswer.CardsChosen) captor.getValue()).cardIds())
                .containsExactly(expectedIds);
    }
}
