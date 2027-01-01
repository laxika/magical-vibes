package com.github.laxika.magicalvibes.ai.interaction;

import java.util.Set;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.planar.PlanarDieResult;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ListPromptAiAnswersTest {

    private static final UUID AI = UUID.randomUUID();
    private static final UUID OPPONENT = UUID.randomUUID();

    static Stream<Arguments> prompts() {
        return Stream.of(
                prompt("an opponent's countered card goes on the bottom", "Bottom",
                        new ChoiceContext.LibraryEndChoice(OPPONENT, List.of(UUID.randomUUID()), "Countered", "Top")
                                .askedOf(AI)),
                prompt("its own card stays at the offered position", "Second from the top",
                        new ChoiceContext.LibraryEndChoice(AI, List.of(UUID.randomUUID()), "Target",
                                "Second from the top").askedOf(AI)),
                prompt("its own card about to leave goes on top", "Top",
                        new ChoiceContext.ObjectLibraryEndChoice(List.of(UUID.randomUUID()), List.of(), List.of())
                                .askedOf(AI, new GameText.ObjectRef(null, "Target", "Target", Set.of()))),
                prompt("cards from its hand go on the bottom", "Bottom",
                        new ChoiceContext.HandCardsLibraryEndChoice(List.of(UUID.randomUUID())).askedOf(AI)),
                prompt("the first planar die roll is ignored", "1: BLANK",
                        new ChoiceContext.IgnoredPlanarDieRollChoice(
                                List.of(PlanarDieResult.BLANK, PlanarDieResult.CHAOS), 1).askedOf(AI)),
                prompt("the front face becomes the back face", "0",
                        new PendingInteraction.ColorChoice(AI, null, null,
                                new ChoiceContext.EnteringBackFaceChoice(null, UUID.randomUUID()),
                                List.of("0", "1"), "Choose a face")),
                prompt("a land with an Adventure is played as the land", "Play Land",
                        new PendingInteraction.ColorChoice(AI, null, null,
                                new ChoiceContext.PlayLandOrCastChoice(CastCardsWithoutPayingManaCostEffect.anyNumber(
                                        Subjects.cardsThisWay(StepKind.EXILE)).playingLandsToo(), UUID.randomUUID(),
                                        Map.of("Play Land", SpellFace.CARD)),
                                List.of("Play Land", "Cast Adventure"), "Play or cast?")));
    }

    private static Arguments prompt(String description, String answer, PendingInteraction interaction) {
        return Arguments.of(Named.of(description, interaction), answer);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("prompts")
    @DisplayName("The AI answers each list prompt with its usual option")
    @SuppressWarnings("unchecked")
    void answers(PendingInteraction interaction, String expected) throws Exception {
        AiGameActions gameActions = mock(AiGameActions.class);
        GameData gameData = new GameData(UUID.randomUUID(), "test", AI, "AI");

        ((AiInteractionStrategy<PendingInteraction>) AiInteractionStrategies.forInteraction(interaction)).answer(
                interaction, new AiInteractionContext(gameData, gameData.id, AI, mock(GameQueryService.class),
                        gameActions));

        ArgumentCaptor<InteractionAnswer> answer = ArgumentCaptor.forClass(InteractionAnswer.class);
        verify(gameActions).answerInteraction(answer.capture());
        assertThat(answer.getValue()).isEqualTo(new InteractionAnswer.ListOptionChosen(expected));
    }
}
