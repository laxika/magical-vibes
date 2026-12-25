package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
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

class CardPromptAiAnswersTest {

    private static final UUID AI = UUID.randomUUID();
    private static final UUID OPPONENT = UUID.randomUUID();
    private static final UUID SOURCE = UUID.randomUUID();
    private static final List<Card> CARDS = List.of(new Card(), new Card(), new Card());
    private static final List<UUID> IDS = CARDS.stream().map(Card::getId).toList();
    private static final GameText TEXT = GameText.plain("Choose");

    static Stream<Arguments> prompts() {
        return Stream.of(
                prompt("a toy outside the game", 1, new PendingInteraction.ApplejackToyChoice(AI, CARDS)),
                prompt("an exiled creature card to copy", 1,
                        new PendingInteraction.ExiledCreatureCopyChoice(AI, SOURCE, IDS)),
                prompt("an exiled creature card to enter as a copy of", 1,
                        new PendingInteraction.ExiledCreatureCopyChoice(AI, null, IDS)),
                prompt("a card of the opponent's library to heist", 1,
                        new PendingInteraction.HeistCardChoice(AI, OPPONENT, CARDS)),
                prompt("an exiled creature card whose abilities are copied", 1,
                        new PendingInteraction.KohExiledCreatureChoice(AI, SOURCE, IDS, null)),
                prompt("an exiled creature card a transformed permanent becomes", 1,
                        new PendingInteraction.LudevicCopyChoice(AI, SOURCE, CARDS)),
                prompt("a planar card for the bottom of the planar deck", 1,
                        new PendingInteraction.PlanarCardChoice(AI, CARDS, IDS, "Choose")),
                prompt("a card in hand to reveal as a land enters", 1,
                        new PendingInteraction.RevealedMatchingHandCardChoice(AI, AI, CARDS, null, "Choose", true)),
                prompt("a spellbook card to put into hand", 1, spellbook(1)),
                prompt("two spellbook cards to put into hand", 2, spellbook(2)),
                prompt("a drafted spellbook card", 1, new PendingInteraction.SpellbookDraftChoice(AI, CARDS, TEXT,
                        false, false, false, List.of(), false, null, 0)),
                prompt("a spellbook card to exile", 1,
                        new PendingInteraction.SpellbookDraftToExileChoice(AI, SOURCE, CARDS, "Source")),
                prompt("a commander whose mana value is used", 1,
                        new PendingInteraction.StingingStudyCommanderChoice(AI, CARDS)),
                prompt("a suspended card to remove time counters from", 1,
                        new PendingInteraction.SuspendedCardTimeCounterChoice(AI, IDS, 2, "Source")));
    }

    private static PendingInteraction spellbook(int count) {
        return new PendingInteraction.SpellbookCardChoice(AI, CARDS, TEXT,
                DraftFromSpellbookEffect.DraftMode.CONJURE_TO_HAND, count, count, true);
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
}
