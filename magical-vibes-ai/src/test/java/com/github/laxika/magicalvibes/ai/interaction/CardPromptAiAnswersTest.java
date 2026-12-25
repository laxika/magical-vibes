package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.effect.DraftCardFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect;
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
                prompt("a suspended card to remove time counters from", new CardChoiceContext.RemoveTimeCounters(2)));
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
