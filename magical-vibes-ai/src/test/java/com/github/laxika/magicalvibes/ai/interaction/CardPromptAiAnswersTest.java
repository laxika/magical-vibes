package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandToLibraryPlacement;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.effect.DraftCardFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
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
import java.util.function.Function;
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
                prompt("an artifact to exile", 1,
                        new PendingInteraction.ArtifactPermanentOrGraveyardCardChoice(AI, IDS, "Choose", null)),
                prompt("an object to behold", 1, new PendingInteraction.BeholdChoice(AI, IDS, "Choose", null)),
                prompt("a commander to copy", 1, new PendingInteraction.CommandZoneCardChoice(AI, IDS, "Choose")),
                prompt("cards in hand to put onto the battlefield together", 2,
                        new PendingInteraction.PutUpToCardsFromHandOntoBattlefieldChoice(
                                AI, IDS, 2, "Source", false, false)),
                prompt("cards in hand each player may put onto the battlefield together", 3,
                        new PendingInteraction.EachPlayerMayPutCardFromHandChoice(AI, IDS, List.of(), List.of(), null,
                                "permanent", "Source", false, null, false, true)),
                prompt("Auras to return attached to creatures", 3,
                        new PendingInteraction.ReturnAurasFromGraveyardChoice(AI, CARDS)),
                prompt("cards drawn this turn to put back or pay life for", 2,
                        new PendingInteraction.SylvanLibraryChoice(AI, IDS, 0, 2)),
                prompt("a card an opponent owns to put into their graveyard", 1,
                        new PendingInteraction.OpponentOwnedExiledCardToGraveyardChoice(AI, IDS)),
                prompt("two cards opponents own to put into their graveyards", 2,
                        new PendingInteraction.TwoOpponentOwnedExiledCardsToGraveyardChoice(AI, IDS)),
                prompt("a creature card for an entering permanent's back face", 1,
                        new PendingInteraction.WerewhatOnEnterChoice(
                                AI, IDS, SOURCE, AI, null, null, true, 0, 0, false, List.of())),
                prompt("a card outside the game to exchange", 1,
                        new PendingInteraction.ExchangeOutsideGameCardChoice(AI, CARDS, null)),
                prompt("cards with a chosen name to exile", 2,
                        new PendingInteraction.MultiZoneExileChoice(AI, IDS, 2, OPPONENT, AI, "Plains")),
                prompt("a creature card or permanent to change perpetually", 1,
                        new PendingInteraction.PerpetualCreatureCardOrPermanentChoice(AI, IDS, "Choose", 1, 1)),
                prompt("a card to give a cost and an ability perpetually", 1,
                        new PendingInteraction.PerpetualHandOrGraveyardCardChoice(AI, CARDS, "Choose", "{1}", null)),
                prompt("exiled cards to separate into two piles", 1,
                        new PendingInteraction.BrilliantUltimatumPileSeparationChoice(AI, IDS)));
    }

    static Stream<Arguments> mostExpensivePrompts() {
        return Stream.of(
                expensive("a card of an opponent's hand or graveyard to exile", offered ->
                        new PendingInteraction.ExileNonlandCardFromTargetHandOrGraveyardChoice(
                                AI, OPPONENT, ids(offered)), 1),
                expensive("a card in hand or graveyard to put onto the battlefield", offered ->
                        new PendingInteraction.PutCardFromHandOrGraveyardChoice(
                                AI, ids(offered), "creature", "Source"), 1),
                expensive("a card in hand each player may put onto the battlefield", offered ->
                        new PendingInteraction.EachPlayerMayPutCardFromHandChoice(AI, ids(offered), List.of(),
                                List.of(), null, "permanent", "Source"), 1),
                expensive("an auctioned card", offered ->
                        new PendingInteraction.PermanentAuctionChoice(AI, offered, ids(offered), List.of(AI)), 1),
                expensive("cards in hand to put on the library", offered ->
                        PendingInteraction.PutCardsFromHandOnLibraryCardChoice.putExactlyOnLibrary(
                                AI, ids(offered), offered, 2, HandToLibraryPlacement.TOP), 2),
                expensive("cards in hand to swap for the top of the library", offered ->
                        PendingInteraction.PutCardsFromHandOnLibraryCardChoice.swapWithLibraryTop(
                                AI, ids(offered), offered), 1));
    }

    private static Arguments expensive(String description, Function<List<Card>, PendingInteraction> prompt,
                                       int chosen) {
        return Arguments.of(Named.of(description, prompt), chosen);
    }

    private static List<UUID> ids(List<Card> cards) {
        return cards.stream().map(Card::getId).toList();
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
        gameData.playerHands.put(AI, CARDS);

        AiInteractionStrategies.forInteraction(interaction).answer(interaction,
                new AiInteractionContext(gameData, gameData.id, AI, mock(GameQueryService.class), gameActions));

        ArgumentCaptor<InteractionAnswer> answer = ArgumentCaptor.forClass(InteractionAnswer.class);
        verify(gameActions).answerInteraction(answer.capture());
        assertThat(answer.getValue()).isEqualTo(new InteractionAnswer.CardsChosen(IDS.subList(0, chosen)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("mostExpensivePrompts")
    @DisplayName("The AI answers prompts for a valuable card with the cards of the highest mana value")
    void answersWithTheMostExpensive(Function<List<Card>, PendingInteraction> prompt, int chosen) throws Exception {
        AiGameActions gameActions = mock(AiGameActions.class);
        GameData gameData = new GameData(UUID.randomUUID(), "test", AI, "AI");
        List<Card> cards = Stream.of("{1}", "{5}", "{3}").map(cost -> {
            Card card = new Card();
            card.setManaCost(cost);
            return card;
        }).toList();
        gameData.playerHands.put(AI, cards);
        gameData.playerHands.put(OPPONENT, cards);
        PendingInteraction interaction = prompt.apply(cards);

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
        PendingInteraction interaction = new PendingInteraction.AttachAurasChoice(
                AI, IDS, SOURCE, "Source", Integer.MAX_VALUE, false);

        AiInteractionStrategies.forInteraction(interaction).answer(interaction,
                new AiInteractionContext(gameData, gameData.id, AI, mock(GameQueryService.class), gameActions));

        verify(gameActions).answerInteraction(new InteractionAnswer.CardsChosen(IDS.subList(1, 3)));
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
