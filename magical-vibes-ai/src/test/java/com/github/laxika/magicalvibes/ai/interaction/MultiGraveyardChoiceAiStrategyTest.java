package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.text.GameText;
import java.util.stream.Stream;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardSubject.TargetGraveyardCards.Together;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.MultiGraveyardChoiceContext;
import com.github.laxika.magicalvibes.model.GraveyardTargets;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.CardPicks;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingPileStep;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceEffect;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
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

        strategy.answer(choiceWithMaximumPower(List.of(threePower, twoPower, onePower), 4), context());

        assertChosen(threePower.getId(), onePower.getId());
    }

    @Test
    @DisplayName("Choice takes nothing when every card exceeds its maximum total power")
    void choiceTakesNothingAboveMaximumTotalPower() throws Exception {
        Card threePower = cardWithPower(3);

        strategy.answer(choiceWithMaximumPower(List.of(threePower), 2), context());

        assertChosen();
    }

    @Test
    @DisplayName("Choice counts a card without a power as 0 toward its maximum total power")
    void choiceCountsMissingPowerAsZero() throws Exception {
        Card twoPower = cardWithPower(2);
        Card noPower = cardWithPower(null);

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
        resolving(UUID.randomUUID(), List.of(
                ChooseCardEffect.upTo(Subjects.cardsInHands(Subjects.eachPlayer(), null), 3, "cards to discard")
                        .eachChooses(Subjects.eachPlayer()),
                new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE))));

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
        resolving(UUID.randomUUID(), List.of(
                ChooseCardEffect.exactly(Subjects.cardsInHands(Subjects.targetPlayer(), null), 1, "cards")
                        .by(Subjects.targetPlayerDeclaredElsewhere()),
                RevealCardsFromHandEffect.cards(Subjects.targetPlayerDeclaredElsewhere(),
                        Subjects.cardsThisWay(StepKind.CHOOSE)).seenOnlyBy(Subjects.you()),
                CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.cardsThisWay(StepKind.CHOOSE))));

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
        resolving(aiPlayerId, List.of(
                ChooseCardEffect.upTo(Subjects.cardsInYourHand(null), 1, "cards"),
                CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.cardsThisWay(StepKind.CHOOSE))));

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(cheap, expensive), 1, "Choose up to 1: cards.", 0), context());

        assertChosen(expensive.getId());
    }

    @Test
    @DisplayName("Choosing the card it gets on another player's effect, the AI takes the most valuable one")
    void cardEnteringUnderItsControlIsMostValuable() throws Exception {
        Card cheap = cardWithManaValue(1);
        Card expensive = cardWithManaValue(5);
        resolving(UUID.randomUUID(), List.of(
                ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.EXILE), "one of the exiled cards")
                        .by(Subjects.triggeringPlayer()),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .underControlOf(Subjects.triggeringPlayer())));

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
    @DisplayName("Takes no second card for one of the filters its source takes one card each for")
    void takesACardForEachFilter() throws Exception {
        Card creature = new Card();
        creature.setType(CardType.CREATURE);
        Card otherCreature = new Card();
        otherCreature.setType(CardType.CREATURE);
        Card artifact = new Card();
        artifact.setType(CardType.ARTIFACT);
        CardTypePredicate creatures = new CardTypePredicate(CardType.CREATURE);
        CardTypePredicate artifacts = new CardTypePredicate(CardType.ARTIFACT);
        CardSubject.TargetGraveyardCards group = CardSubject.TargetGraveyardCards.upTo(null,
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, new Fixed(2))
                .choosing(new Together.OneForEach(List.of(creatures, artifacts)));
        Stream.of(creature, otherCreature, artifact).forEach(card -> {
            when(gameQueryService.findCardInGraveyardById(gameData, card.getId())).thenReturn(card);
            lenient().when(gameQueryService.matchesCardPredicate(eq(card), any(), any(), any())).thenAnswer(call ->
                    call.getArgument(1).equals(new CardTypePredicate(card.getType())));
        });

        strategy.answer(choiceUpTo(2, new Card(), group, creature, otherCreature, artifact), context());

        assertChosen(creature.getId(), artifact.getId());
    }

    @Test
    @DisplayName("Takes two cards that share a creature type where its source asks for such a pair")
    void takesAPairSharingACreatureType() throws Exception {
        Card loner = new Card();
        Card first = new Card();
        Card second = new Card();
        CardSubject.TargetGraveyardCards group = CardSubject.TargetGraveyardCards.upTo(null,
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, new Fixed(2)).exactly()
                .choosing(new Together.SharingACreatureType());
        lenient().when(gameQueryService.shareCreatureType(any(), eq(first), eq(second))).thenReturn(true);

        strategy.answer(choiceUpTo(2, new Card(), group, loner, first, second), context());

        assertChosen(first.getId(), second.getId());
    }

    @Test
    @DisplayName("Takes no second card with a name it has taken for a triggered ability that asks for different names")
    void takesDifferentNamesForATriggeredAbility() throws Exception {
        Card boar = new Card();
        boar.setName("Boar");
        Card otherBoar = new Card();
        otherBoar.setName("Boar");
        Card pig = new Card();
        pig.setName("Pig");
        StackEntry trigger = TestStackDoor.triggered(new Card(), aiPlayerId, "Trigger", List.of(
                new PutCardsOntoBattlefieldEffect(Subjects.targetGraveyardCards(null,
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 3).choosing(new Together.WithDifferentNames()))));
        for (Card card : List.of(boar, otherBoar, pig)) {
            when(gameQueryService.findCardInGraveyardById(gameData, card.getId())).thenReturn(card);
        }

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(aiPlayerId, List.of(boar, otherBoar, pig), 3,
                GameText.plain("Choose cards."), 0, null, null, null,
                new MultiGraveyardChoiceContext.TriggerTargets(trigger)), context());

        assertChosen(boar.getId(), pig.getId());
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
        CardSubject.TargetGraveyardCards group = CardSubject.TargetGraveyardCards.upTo(null,
                GraveyardSearchScope.ALL_GRAVEYARDS, new Fixed(4));
        when(gameQueryService.findGraveyardOwnerById(any(), any()))
                .thenAnswer(invocation -> {
                    UUID cardId = invocation.getArgument(1);
                    return ownFirst.getId().equals(cardId) || ownSecond.getId().equals(cardId)
                            ? aiPlayerId : opponentId;
                });

        strategy.answer(choiceUpTo(4, source, group, ownFirst, ownSecond, opponentFirst, opponentSecond), context());

        assertChosen(ownFirst.getId(), opponentFirst.getId());
    }

    @Test
    @DisplayName("A card chosen from its own graveyard that enters under its control is its most valuable, whoever's effect it is")
    void cardFromOwnGraveyardEnteringUnderItsControlIsMostValuable() throws Exception {
        Card cheap = cardWithManaValue(1);
        Card expensive = cardWithManaValue(5);
        resolving(UUID.randomUUID(), PutCardsOntoBattlefieldEffect.fromGraveyardsOf(
                        Subjects.eachPlayer(), 1, null, "a card").steps());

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
        resolving(aiPlayerId, List.of(
                ChooseCardEffect.upTo(Subjects.cardsInYourGraveyard(null), 3, "cards").withDifferentManaValues()));

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(one, three, otherThree), 3, "Choose up to 3: cards.", 0), context());

        assertChosen(three.getId(), one.getId());
    }

    @Test
    @DisplayName("Of cards that must each stand for a card type of their own it leaves out those that can't")
    void differentCardTypesLeavesOutTheAlike() throws Exception {
        Card first = cardWithManaValue(1);
        Card alike = cardWithManaValue(1);
        Card other = cardWithManaValue(1);
        gameData.playerGraveyards.put(aiPlayerId, new ArrayList<>(List.of(first, alike, other)));
        resolving(aiPlayerId, List.of(
                ChooseCardEffect.upTo(Subjects.cardsInYourGraveyard(null), 16, "cards").withDifferentCardTypes()));
        when(gameQueryService.canAssignDistinctCardTypes(any(), any(), any())).thenAnswer(invocation ->
                !invocation.<List<Card>>getArgument(1).containsAll(List.of(first, alike)));

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(first, alike, other), 2, "Choose up to 2: cards.", 0), context());

        assertChosen(first.getId(), other.getId());
    }

    @Test
    @DisplayName("Cards a resolving effect asks for that is no card choice step keep the order offered")
    void anotherEffectsQuestionKeepsOfferedOrder() throws Exception {
        Card cheap = new Card();
        cheap.setManaCost("{1}");
        Card expensive = new Card();
        expensive.setManaCost("{5}");
        gameData.playerGraveyards.put(aiPlayerId, new ArrayList<>(List.of(cheap, expensive)));
        resolving(aiPlayerId, List.of(new CollectEvidenceEffect(1)));

        strategy.answer(new PendingInteraction.MultiGraveyardChoice(
                aiPlayerId, List.of(cheap, expensive), 1, "Collect evidence 1.", 1), context());

        assertChosen(cheap.getId());
    }

    private void resolvingCardChoiceOf(UUID controllerId) {
        resolving(controllerId, List.of(ChooseCardEffect.oneOf(Subjects.cardsInYourGraveyard(null), "a card")));
    }

    /** The first of {@code effects} waits for the cards the player chooses. */
    private void resolving(UUID controllerId, List<CardEffect> effects) {
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), controllerId, "Source", effects,
                (UUID) null, (UUID) null);
        entry.setResolvingEffectIndex(0);
        entry.setProgress(CardPicks.asking(0));
        gameData.pendingEffectResolutionEntry = entry;
        gameData.pendingEffectResolutionIndex = 0;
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

    /** The choice of up to {@code most} of {@code cards} for {@code group}, a target group of {@code spell}, being cast. */
    private PendingInteraction.MultiGraveyardChoice choiceUpTo(int most, Card spell,
                                                               CardSubject.TargetGraveyardCards group, Card... cards) {
        return new PendingInteraction.MultiGraveyardChoice(aiPlayerId, List.of(cards), most,
                GameText.plain("Choose cards."), 0, null, null, null, new MultiGraveyardChoiceContext.SpellTargets(
                new GraveyardTargets(spell, aiPlayerId, List.of(group), 0, null, false, false, null, null),
                List.of(new GraveyardTargets.TargetQuestion(group, List.of(), 0, 4, null)), null, List.of()));
    }
}
