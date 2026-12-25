package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandToLibraryPlacement;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AttachAurasToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.BeholdEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.CraftMaterialCost;
import com.github.laxika.magicalvibes.model.effect.DoomsdayEffect;
import com.github.laxika.magicalvibes.model.effect.DraftCardFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayPutCardFromHandToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ExchangeCardFromOutsideGameWithHandEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileInstantOrSorcerySpellCost;
import com.github.laxika.magicalvibes.model.effect.ExileNonlandCardFromTargetHandOrGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.IntuitionEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardExiledWithSourceIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCardFromHandOrGraveyardOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsFromGraveyardOnBottomOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutTwoOpponentOwnedExiledCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutUpToCardsFromHandOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveTimeCounterFromPermanentOrSuspendedCardCost;
import com.github.laxika.magicalvibes.model.effect.ReturnAurasFromGraveyardAttachedToCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTwoCardsSharingColorCost;
import com.github.laxika.magicalvibes.model.effect.RevealUpToFiveNonlandCardsFromHandThenCreateTreasureTokensEffect;
import com.github.laxika.magicalvibes.model.effect.RevealXCardsFromHandCost;
import com.github.laxika.magicalvibes.model.effect.ScrollRackEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryForCardsToTopEffect;
import com.github.laxika.magicalvibes.model.effect.SylvanLibraryDrawEffect;
import com.github.laxika.magicalvibes.model.effect.VerdantMasteryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class CardPromptAiAnswersTest {

    private static final UUID AI = UUID.randomUUID();
    private static final UUID OPPONENT = UUID.randomUUID();
    private static final UUID SOURCE = UUID.randomUUID();
    private static final List<Card> CARDS = List.of(new Card(), new Card(), new Card());
    private static final List<UUID> IDS = CARDS.stream().map(Card::getId).toList();
    private static final GameText TEXT = GameText.plain("Choose");
    private static final CardChoiceContext SPELLBOOK = new CardChoiceContext.PutSpellbookCardsIntoHand(
            DraftFromSpellbookEffect.DraftMode.CONJURE_TO_HAND, true);

    static Stream<Arguments> prompts() {
        return Stream.of(
                prompt("a toy outside the game", new CardChoiceContext.MakeTokenOfOutsideGameToy()),
                prompt("an exiled creature card to copy", new CardChoiceContext.CopyExiledCard(SOURCE)),
                prompt("an exiled creature card to enter as a copy of", new CardChoiceContext.EnterAsCopy()),
                prompt("a card of the opponent's library to heist", new CardChoiceContext.Heist(OPPONENT)),
                prompt("an exiled creature card whose abilities are copied",
                        new CardChoiceContext.RememberExiledCard(SOURCE, null)),
                prompt("an exiled creature card a transformed permanent becomes",
                        new CardChoiceContext.BecomeCopyWithCounters(SOURCE, 3)),
                prompt("a planar card for the bottom of the planar deck",
                        new CardChoiceContext.OrderTopPlanarCards(CARDS)),
                prompt("a card in hand to reveal as a land enters", new CardChoiceContext.RevealAsLandEnters(null)),
                prompt("a spellbook card to put into hand", SPELLBOOK),
                prompt("two spellbook cards to put into hand", 2, new PendingInteraction.CardPick(
                        AI, CARDS, SelectionCount.exactly(2), TEXT, SPELLBOOK)),
                prompt("a drafted spellbook card", new CardChoiceContext.DraftSpellbookCard(
                        new DraftCardFromSpellbookEffect(List.of()), TEXT, 0)),
                prompt("a spellbook card to exile", new CardChoiceContext.ExileSpellbookCard(
                        SOURCE, true, CardChoiceContext.ExileSpellbookCard.AsEnters.NONE)),
                prompt("a commander whose mana value is used", new CardChoiceContext.DrawAndLoseLifeByManaValue()),
                prompt("a suspended card to remove time counters from", new CardChoiceContext.RemoveTimeCounters(2)),
                prompt("exiled cards to cast without paying", 2, upTo(2, new CardChoiceContext.CastWithoutPaying())),
                prompt("exiled copies to cast without paying", 3,
                        upTo(3, new CardChoiceContext.CastCopiesWithoutPaying(IDS, null))),
                prompt("an exiled card to cast for its mana cost", 1, upTo(1, new CardChoiceContext.CastForManaCost())),
                prompt("the order copies are cast in", 3, new PendingInteraction.CardPick(AI, CARDS,
                        SelectionCount.exactly(3), TEXT, new CardChoiceContext.CastCopiesWithoutPaying(IDS, null))),
                prompt("an exiled card that may be played later", new CardChoiceContext.MayPlayExiledCard(
                        Duration.UNTIL_END_OF_YOUR_NEXT_TURN, false, AnyManaSpending.NONE)),
                prompt("an exiled land card to put onto the battlefield", 1,
                        upTo(1, new CardChoiceContext.PutOntoBattlefield())),
                prompt("a card of a pool to cast without paying", 1,
                        upTo(1, new CardChoiceContext.CastOneWithoutPaying())),
                prompt("a card the others are cast without",
                        new CardChoiceContext.SetAsideThenCastOthers(OPPONENT, IDS, 2)),
                prompt("a card the step that asked goes on with", forEffect(new BeholdEffect(CardSubtype.DRAGON))),
                prompt("cards in hand to put onto the battlefield together", 2, upTo(2, forEffect(
                        new PutUpToCardsFromHandOntoBattlefieldEffect(new CardTruePredicate(), "permanent", 2)))),
                prompt("cards in hand each player may put onto the battlefield together", 3,
                        upTo(3, eachPlayerMayPut())),
                prompt("Auras to return attached to creatures", 3,
                        upTo(3, forEffect(new ReturnAurasFromGraveyardAttachedToCreaturesEffect()))),
                prompt("cards drawn this turn to put back or pay life for", 2,
                        upTo(2, forEffect(new SylvanLibraryDrawEffect()))),
                prompt("a card an opponent owns to put into their graveyard", 1,
                        upTo(1, forEffect(new PutOpponentOwnedExiledCardIntoGraveyardEffect()))),
                prompt("two cards opponents own to put into their graveyards", 2, new PendingInteraction.CardPick(
                        AI, CARDS, SelectionCount.exactlyOrNone(2), TEXT,
                        forEffect(new PutTwoOpponentOwnedExiledCardsIntoGraveyardEffect()))),
                prompt("a creature card for an entering permanent's back face", 1,
                        upTo(1, new CardChoiceContext.ExileAsBackFace(
                                SOURCE, AI, null, null, true, 0, 0, false, List.of()))),
                prompt("a card outside the game to exchange", 1,
                        upTo(1, forEffect(new ExchangeCardFromOutsideGameWithHandEffect(null)))),
                prompt("cards with a chosen name to exile", 2, upTo(2, new CardChoiceContext.ExileFoundCards(
                        OPPONENT, "Plains", null, null, List.of(),
                        CardChoiceContext.ExileFoundCards.SearchedZones.NONE, true))),
                prompt("exiled cards to separate into two piles", 1,
                        upTo(3, new CardChoiceContext.SeparateIntoPiles())),
                prompt("graveyard cards to put on the library as a cost", 2,
                        costs(SelectionCount.exactly(2), new PutCardsFromGraveyardOnBottomOfLibraryCost(2))),
                prompt("graveyard cards of one graveyard to exile as a cost", 2, costs(SelectionCount.exactly(2),
                        ExileCardsFromGraveyardCost.fromSingleGraveyard(2, CardType.CREATURE))),
                prompt("a spell to exile as a cost", 1,
                        costs(SelectionCount.exactly(1), new ExileInstantOrSorcerySpellCost())),
                prompt("a card exiled with the source to put into a graveyard as a cost", 1,
                        costs(SelectionCount.exactly(1), new PutCardExiledWithSourceIntoGraveyardCost())),
                prompt("an opponent's exiled card to put into a graveyard as a cost", 1,
                        costs(SelectionCount.exactly(1), new PutOpponentOwnedExiledCardIntoGraveyardCost())),
                prompt("a card to remove a time counter from as a cost", 1, costs(SelectionCount.exactly(1),
                        new RemoveTimeCounterFromPermanentOrSuspendedCardCost())),
                prompt("two craft materials", 2,
                        costs(SelectionCount.exactly(2), CraftMaterialCost.twoSharingCardType())),
                prompt("one or more craft materials", 3,
                        costs(SelectionCount.atLeast(1, 3), CraftMaterialCost.oneOrMore())),
                prompt("hand cards to reveal as a cost", 3,
                        costs(SelectionCount.exactly(3), new RevealXCardsFromHandCost(null))),
                prompt("two of the hand cards that may be revealed as a cost", 2,
                        costs(SelectionCount.exactly(2), new RevealTwoCardsSharingColorCost())),
                prompt("hand cards to reveal as a permanent enters", 3,
                        upTo(3, new CardChoiceContext.AmplifyReveal(null))),
                prompt("up to five hand cards to reveal", 3, upTo(3, forEffect(
                        new RevealUpToFiveNonlandCardsFromHandThenCreateTreasureTokensEffect()))),
                prompt("cards of library and graveyard to keep", 2, exactly(2, forEffect(new DoomsdayEffect()))),
                prompt("library cards to reveal", 3, exactly(3, forEffect(IntuitionEffect.cards(3)))),
                prompt("library cards to put on top", 2, upTo(2, forEffect(
                        new SearchLibraryForCardsToTopEffect(new CardTruePredicate(), 2)))),
                prompt("two library cards to put on top", 2, exactly(2, forEffect(
                        SearchLibraryForCardsToTopEffect.exact(new Fixed(2))))),
                prompt("revealed cards for the searcher's hand", 2,
                        exactly(2, new CardChoiceContext.HandRestIntoLibrary(OPPONENT, CARDS))),
                prompt("basic land cards to reveal", 3, upTo(3, forEffect(new VerdantMasteryEffect(true)))),
                prompt("a revealed land for the opponent", 1,
                        exactly(1, new CardChoiceContext.DistributeFoundLands(OPPONENT, null, CARDS))),
                prompt("revealed lands for its own battlefield", 2,
                        exactly(2, new CardChoiceContext.DistributeFoundLands(null, null, CARDS))));
    }

    private static PendingInteraction costs(SelectionCount count, CostEffect cost) {
        return new PendingInteraction.CardPick(AI, CARDS, count, TEXT, new CardChoiceContext.ActivationCost(cost));
    }

    static Stream<Arguments> cheapestPrompts() {
        return Stream.of(
                Arguments.of(Named.of("two cards of its graveyard to exile as a cost",
                        new ExileCardsFromGraveyardCost(2, null)), 2, 2),
                Arguments.of(Named.of("cards of its graveyard to collect evidence with",
                        new CollectEvidenceCost(4)), 0, 3));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cheapestPrompts")
    @DisplayName("The AI pays a graveyard exile cost with as many cards as it takes, the cheapest first")
    void exilesTheCheapestCards(CostEffect cost, int minimum, int maximum) throws Exception {
        AiGameActions gameActions = mock(AiGameActions.class);
        GameData gameData = new GameData(UUID.randomUUID(), "test", AI, "AI");
        List<Card> cards = Stream.of("{5}", "{1}", "{3}").map(manaCost -> {
            Card card = new Card();
            card.setManaCost(manaCost);
            return card;
        }).toList();
        PendingInteraction interaction = new PendingInteraction.CardPick(AI, cards,
                SelectionCount.atLeast(minimum, maximum), TEXT, new CardChoiceContext.ActivationCost(cost));

        AiInteractionStrategies.forInteraction(interaction).answer(interaction,
                new AiInteractionContext(gameData, gameData.id, AI, mock(GameQueryService.class), gameActions));

        verify(gameActions).answerInteraction(new InteractionAnswer.CardsChosen(
                List.of(cards.get(1).getId(), cards.get(2).getId(), cards.get(0).getId()).subList(0, maximum)));
    }

    static Stream<Arguments> mostExpensivePrompts() {
        return Stream.of(
                expensive("a card of an opponent's hand or graveyard to exile", SelectionCount.exactly(1),
                        forEffect(new ExileNonlandCardFromTargetHandOrGraveyardEffect(true)), 1),
                expensive("a card in hand or graveyard to put onto the battlefield", SelectionCount.upTo(1),
                        forEffect(new PutCardFromHandOrGraveyardOntoBattlefieldEffect(
                                new CardTruePredicate(), "creature")), 1),
                expensive("a card in hand each player may put onto the battlefield", SelectionCount.upTo(1),
                        eachPlayerMayPut(), 1),
                expensive("an auctioned card", SelectionCount.exactly(1),
                        new CardChoiceContext.AuctionPick(AI, List.of(), List.of(AI)), 1),
                expensive("cards in hand to put on the library", SelectionCount.exactly(2),
                        new CardChoiceContext.PutOnLibrary(HandToLibraryPlacement.TOP), 2),
                expensive("cards in hand to swap for the top of the library", SelectionCount.upTo(3),
                        forEffect(new ScrollRackEffect()), 1));
    }

    private static CardChoiceContext forEffect(CardEffect effect) {
        return new CardChoiceContext.ForEffect(effect);
    }

    private static CardChoiceContext eachPlayerMayPut() {
        return new CardChoiceContext.EachPlayerMayPut(List.of(), List.of(),
                EachPlayerMayPutCardFromHandToBattlefieldEffect.showAndTell(), "Source", false, null);
    }

    private static Arguments expensive(String description, SelectionCount count, CardChoiceContext context,
                                       int chosen) {
        return Arguments.of(Named.of(description, context), count, chosen);
    }

    private static PendingInteraction exactly(int count, CardChoiceContext context) {
        return new PendingInteraction.CardPick(AI, CARDS, SelectionCount.exactly(count), TEXT, context);
    }

    private static PendingInteraction upTo(int max, CardChoiceContext context) {
        return PendingInteraction.CardPick.upTo(max, AI, CARDS, TEXT, context);
    }

    private static Arguments prompt(String description, CardChoiceContext context) {
        return prompt(description, 1, PendingInteraction.CardPick.one(AI, CARDS, TEXT, context));
    }

    private static Arguments prompt(String description, int chosen, PendingInteraction interaction) {
        return Arguments.of(Named.of(description, interaction), chosen);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("prompts")
    @DisplayName("The AI answers each card prompt with the first cards offered")
    void answers(PendingInteraction interaction, int chosen) throws Exception {
        AiGameActions gameActions = mock(AiGameActions.class);
        GameData gameData = new GameData(UUID.randomUUID(), "test", AI, "AI");

        AiInteractionStrategies.forInteraction(interaction).answer(interaction,
                new AiInteractionContext(gameData, gameData.id, AI, mock(GameQueryService.class), gameActions));

        ArgumentCaptor<InteractionAnswer> answer = ArgumentCaptor.forClass(InteractionAnswer.class);
        verify(gameActions).answerInteraction(answer.capture());
        assertThat(answer.getValue()).isEqualTo(new InteractionAnswer.CardsChosen(IDS.subList(0, chosen)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("mostExpensivePrompts")
    @DisplayName("The AI answers prompts for a valuable card with the cards of the highest mana value")
    void answersWithTheMostExpensive(CardChoiceContext context, SelectionCount count, int chosen) throws Exception {
        AiGameActions gameActions = mock(AiGameActions.class);
        GameData gameData = new GameData(UUID.randomUUID(), "test", AI, "AI");
        List<Card> cards = Stream.of("{1}", "{5}", "{3}").map(cost -> {
            Card card = new Card();
            card.setManaCost(cost);
            return card;
        }).toList();
        PendingInteraction interaction = new PendingInteraction.CardPick(AI, cards, count, TEXT, context);

        AiInteractionStrategies.forInteraction(interaction).answer(interaction,
                new AiInteractionContext(gameData, gameData.id, AI, mock(GameQueryService.class), gameActions));

        verify(gameActions).answerInteraction(new InteractionAnswer.CardsChosen(
                List.of(cards.get(1).getId(), cards.get(2).getId()).subList(0, chosen)));
    }

    @Test
    @DisplayName("Of attachments offered from the battlefield too, the AI takes only its own hand's and graveyard's")
    void attachesOnlyItsOwnCards() throws Exception {
        AiGameActions gameActions = mock(AiGameActions.class);
        GameData gameData = new GameData(UUID.randomUUID(), "test", AI, "AI");
        gameData.playerGraveyards.put(AI, List.of(CARDS.get(1)));
        gameData.playerHands.put(AI, List.of(CARDS.get(2)));
        PendingInteraction interaction = upTo(3, forEffect(new AttachAurasToSourceEffect()));

        AiInteractionStrategies.forInteraction(interaction).answer(interaction,
                new AiInteractionContext(gameData, gameData.id, AI, mock(GameQueryService.class), gameActions));

        verify(gameActions).answerInteraction(new InteractionAnswer.CardsChosen(IDS.subList(1, 3)));
    }

    @Test
    @DisplayName("The AI attaches no more of its own cards than it may choose")
    void attachesNoMoreThanAllowed() throws Exception {
        AiGameActions gameActions = mock(AiGameActions.class);
        GameData gameData = new GameData(UUID.randomUUID(), "test", AI, "AI");
        gameData.playerHands.put(AI, CARDS);
        PendingInteraction interaction = upTo(1, forEffect(new AttachAurasToSourceEffect(false, 1)));

        AiInteractionStrategies.forInteraction(interaction).answer(interaction,
                new AiInteractionContext(gameData, gameData.id, AI, mock(GameQueryService.class), gameActions));

        verify(gameActions).answerInteraction(new InteractionAnswer.CardsChosen(IDS.subList(0, 1)));
    }

    @Test
    @DisplayName("The AI declines a choice of exactly two cards or none when only one is offered")
    void declinesWhenTooFewAreOffered() throws Exception {
        AiGameActions gameActions = mock(AiGameActions.class);
        GameData gameData = new GameData(UUID.randomUUID(), "test", AI, "AI");
        PendingInteraction interaction = new PendingInteraction.CardPick(AI, CARDS.subList(0, 1),
                SelectionCount.exactlyOrNone(2), TEXT,
                forEffect(new PutTwoOpponentOwnedExiledCardsIntoGraveyardEffect()));

        AiInteractionStrategies.forInteraction(interaction).answer(interaction,
                new AiInteractionContext(gameData, gameData.id, AI, mock(GameQueryService.class), gameActions));

        verify(gameActions).answerInteraction(new InteractionAnswer.CardsChosen(List.of()));
    }

    @Test
    @DisplayName("Of cards to cast within a total mana value, the AI skips each one the earlier ones leave no room for")
    void castsWithinATotalManaValue() throws Exception {
        AiGameActions gameActions = mock(AiGameActions.class);
        GameData gameData = new GameData(UUID.randomUUID(), "test", AI, "AI");
        List<Card> cards = Stream.of("{3}", "{4}", "{2}").map(cost -> {
            Card card = new Card();
            card.setManaCost(cost);
            gameData.addToExile(AI, card);
            return card;
        }).toList();
        PendingInteraction interaction = PendingInteraction.CardPick.upTo(3, AI, cards, TEXT,
                new CardChoiceContext.CastWithoutPaying(5, null));

        AiInteractionStrategies.forInteraction(interaction).answer(interaction,
                new AiInteractionContext(gameData, gameData.id, AI, mock(GameQueryService.class), gameActions));

        verify(gameActions).answerInteraction(new InteractionAnswer.CardsChosen(
                List.of(cards.get(0).getId(), cards.get(2).getId())));
    }

    @Test
    @DisplayName("The AI doesn't answer a card prompt another player is asked")
    void anotherPlayersPromptIsNotAnswered() throws Exception {
        AiGameActions gameActions = mock(AiGameActions.class);
        GameData gameData = new GameData(UUID.randomUUID(), "test", AI, "AI");
        PendingInteraction interaction = PendingInteraction.CardPick.one(OPPONENT, CARDS, TEXT, SPELLBOOK);

        AiInteractionStrategies.forInteraction(interaction).answer(interaction,
                new AiInteractionContext(gameData, gameData.id, AI, mock(GameQueryService.class), gameActions));

        verifyNoInteractions(gameActions);
    }
}
