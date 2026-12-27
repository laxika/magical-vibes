package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingPileStep;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.SeparateIntoPilesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@DisplayName("The AI's answers to yes / no choices of a resolving effect")
class MayAbilityChoiceAiStrategyTest {

    private final AiGameActions gameActions = mock(AiGameActions.class);
    private final UUID aiPlayerId = UUID.randomUUID();
    private final GameData gameData = new GameData(UUID.randomUUID(), "test", aiPlayerId, "AI");
    private final UUID land = exiled(CardType.LAND, null);
    private final UUID cheap = exiled(CardType.INSTANT, "{1}");
    private final UUID expensive = exiled(CardType.INSTANT, "{5}");

    @Test
    @DisplayName("Of two piles of cards it chooses between for itself, it takes the one worth more")
    void takesThePileWorthMore() throws Exception {
        verifyAnswer(List.of(expensive), List.of(cheap, land), true);
    }

    @Test
    @DisplayName("It takes the second pile when that one is worth more")
    void takesTheSecondPileWorthMore() throws Exception {
        verifyAnswer(List.of(cheap, land), List.of(expensive), false);
    }

    @Test
    @DisplayName("It takes the first of two equal piles")
    void takesTheFirstOfEqualPiles() throws Exception {
        verifyAnswer(List.of(cheap), List.of(land), true);
    }

    private void verifyAnswer(List<UUID> pile1, List<UUID> pile2, boolean accepted) throws Exception {
        gameData.queueInteraction(PendingPileStep.choosing(
                SeparateIntoPilesEffect.cards(Subjects.cardsThisWay(StepKind.EXILE), Subjects.you(), "piles"),
                new PendingPileStep.Separation(new PendingPileStep.Group(UUID.randomUUID(), aiPlayerId,
                        List.of(land, cheap, expensive)), pile1, pile2), List.of(), List.of(), List.of()));

        new MayAbilityChoiceAiStrategy().answer(
                new PendingInteraction.MayAbilityChoice(aiPlayerId, GameText.plain("Choose a pile."), null),
                new AiInteractionContext(gameData, gameData.id, aiPlayerId, mock(GameQueryService.class), gameActions));

        verify(gameActions).answerInteraction(new InteractionAnswer.MayAbilityChosen(accepted));
    }

    private UUID exiled(CardType type, String manaCost) {
        Card card = new Card();
        card.setName(type.name());
        card.setType(type);
        card.setManaCost(manaCost);
        gameData.addToExile(aiPlayerId, card);
        return card.getId();
    }
}
