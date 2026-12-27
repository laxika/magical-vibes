package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingPileStep;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.SeparateIntoPilesEffect;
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
    @DisplayName("Separating cards into two piles puts half of them in the first")
    void separatesCardsIntoEvenPiles() throws Exception {
        List<Card> cards = List.of(new Card(), new Card(), new Card(), new Card());
        gameData.queueInteraction(PendingPileStep.separating(
                SeparateIntoPilesEffect.cards(Subjects.cardsThisWay(StepKind.EXILE), Subjects.you(), "piles"),
                new PendingPileStep.Group(aiPlayerId, UUID.randomUUID(), cards.stream().map(Card::getId).toList()),
                List.of(), List.of(), List.of()));

        strategy.answer(choiceWithMaximumManaValue(cards, 100), context());

        assertChosen(cards.get(0).getId(), cards.get(1).getId());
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
    @DisplayName("Choice does not exceed its maximum total power and considers later cards that fit")
    void choiceStaysWithinMaximumTotalPower() throws Exception {
        Card threePower = cardWithPower(3);
        Card twoPower = cardWithPower(2);
        Card onePower = cardWithPower(1);
        gameData.graveyardTargetOperation.effects = new ArrayList<>();

        strategy.answer(choiceWithMaximumPower(List.of(threePower, twoPower, onePower), 4), context());

        assertChosen(threePower.getId(), onePower.getId());
    }

    @Test
    @DisplayName("Choice takes nothing when every card exceeds its maximum total power")
    void choiceTakesNothingAboveMaximumTotalPower() throws Exception {
        Card threePower = cardWithPower(3);
        gameData.graveyardTargetOperation.effects = new ArrayList<>();

        strategy.answer(choiceWithMaximumPower(List.of(threePower), 2), context());

        assertChosen();
    }

    @Test
    @DisplayName("Choice counts a card without a power as 0 toward its maximum total power")
    void choiceCountsMissingPowerAsZero() throws Exception {
        Card twoPower = cardWithPower(2);
        Card noPower = cardWithPower(null);
        gameData.graveyardTargetOperation.effects = new ArrayList<>();

        strategy.answer(choiceWithMaximumPower(List.of(twoPower, noPower), 2), context());

        assertChosen(twoPower.getId(), noPower.getId());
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
    @DisplayName("Among its own hand and graveyard together the AI takes the highest mana value, a graveyard card before an equal one in hand")
    void ownHandAndGraveyardChoiceTakesMostValuable() throws Exception {
        Card landInHand = cardWithManaValue(0);
        Card expensive = cardWithManaValue(5);
        Card landInGraveyard = cardWithManaValue(0);
        gameData.playerHands.put(aiPlayerId, new ArrayList<>(List.of(landInHand, expensive)));
        gameData.playerGraveyards.put(aiPlayerId, new ArrayList<>(List.of(landInGraveyard)));
        resolvingCardChoiceOf(aiPlayerId);

        strategy.answer(choice(List.of(landInHand, expensive, landInGraveyard)), context());

        assertChosen(expensive.getId(), landInGraveyard.getId());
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
    @DisplayName("Choosing the card it gets on another player's effect, the AI takes the most valuable one")
    void cardEnteringUnderItsControlIsMostValuable() throws Exception {
        Card cheap = cardWithManaValue(1);
        Card expensive = cardWithManaValue(5);
        resolvingCardChoiceOf(UUID.randomUUID());
        gameData.pendingEffectResolutionEntry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(),
                UUID.randomUUID(), "Source", List.of(
                ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.EXILE), "one of the exiled cards")
                        .by(Subjects.triggeringPlayer()),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .underControlOf(Subjects.triggeringPlayer())), (UUID) null, (UUID) null);
        gameData.pendingEffectResolutionEntry.setResolvingEffectIndex(0);

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(cheap, expensive), 1, "Choose one of the exiled cards.", 1), context());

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

    @Test
    @DisplayName("A card chosen from its own graveyard that enters under its control is its most valuable, whoever's effect it is")
    void cardFromOwnGraveyardEnteringUnderItsControlIsMostValuable() throws Exception {
        Card cheap = cardWithManaValue(1);
        Card expensive = cardWithManaValue(5);
        resolvingCardChoiceOf(UUID.randomUUID());
        gameData.pendingEffectResolutionEntry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(),
                UUID.randomUUID(), "Source", PutCardsOntoBattlefieldEffect.fromGraveyardsOf(
                        Subjects.eachPlayer(), 1, null, "a card").steps(), (UUID) null, (UUID) null);
        gameData.pendingEffectResolutionEntry.setResolvingEffectIndex(0);

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(cheap, expensive), 1, "Choose a card.", 1), context());

        assertChosen(expensive.getId());
    }

    @Test
    @DisplayName("Of cards that must have different mana values it takes its most valuable, one of each mana value")
    void differentManaValuesTakesOneOfEach() throws Exception {
        Card one = cardWithManaValue(1);
        Card three = cardWithManaValue(3);
        Card otherThree = cardWithManaValue(3);
        gameData.playerGraveyards.put(aiPlayerId, new ArrayList<>(List.of(one, three, otherThree)));
        resolvingCardChoiceOf(aiPlayerId);
        gameData.pendingEffectResolutionEntry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(),
                aiPlayerId, "Source", List.of(
                ChooseCardEffect.upTo(Subjects.cardsInYourGraveyard(null), 3, "cards").withDifferentManaValues()),
                (UUID) null, (UUID) null);
        gameData.pendingEffectResolutionEntry.setResolvingEffectIndex(0);

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(one, three, otherThree), 3, "Choose up to 3: cards.", 0), context());

        assertChosen(three.getId(), one.getId());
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

    private PendingInteraction.MultiGraveyardChoice choiceWithMaximumPower(List<Card> cards, int maximumTotalPower) {
        return new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, cards, cards.size(), "Choose any number of cards.", 0, null, null, maximumTotalPower);
    }

    private Card cardWithPower(Integer power) {
        Card card = new Card();
        when(gameQueryService.getEffectiveCardPower(gameData, card)).thenReturn(power);
        return card;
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
