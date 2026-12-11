package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class PlanarAndSpellbookAiStrategyTest {

    private final UUID playerId = UUID.randomUUID();
    private final GameData gameData = new GameData(UUID.randomUUID(), "test", playerId, "AI");
    private final AiGameActions actions = mock(AiGameActions.class);
    private final AiInteractionContext context =
            new AiInteractionContext(gameData, gameData.id, playerId, null, actions);

    @Test
    @DisplayName("A planar choice selects exactly one of the eligible planes")
    void planarChoiceSelectsOnlyOneEligiblePlane() throws Exception {
        Card excluded = new Card();
        Card first = new Card();
        Card second = new Card();
        answer(new PendingInteraction.PlanarCardChoice(playerId, List.of(excluded, first, second),
                List.of(first.getId(), second.getId()), "Choose a plane"));

        verify(actions).answerInteraction(new InteractionAnswer.CardsChosen(List.of(first.getId())));
    }

    @Test
    @DisplayName("A spellbook draft to exile selects exactly one offered card")
    void spellbookDraftToExileSelectsExactlyOneOfferedCard() throws Exception {
        Card first = new Card();
        Card second = new Card();
        answer(new PendingInteraction.SpellbookDraftToExileChoice(playerId, UUID.randomUUID(),
                List.of(first, second), "The Mystical Archive"));

        verify(actions).answerInteraction(new InteractionAnswer.CardsChosen(List.of(first.getId())));
    }

    @Test
    @DisplayName("The strategies don't answer a choice another player makes")
    void strategiesDoNotAnswerForAnotherPlayer() throws Exception {
        UUID otherPlayerId = UUID.randomUUID();
        answer(new PendingInteraction.PlanarCardChoice(otherPlayerId, List.of(), List.of(), "Choose"));

        verifyNoInteractions(actions);
    }

    private void answer(PendingInteraction interaction) throws Exception {
        AiInteractionStrategies.forInteraction(interaction).answer(interaction, context);
    }
}
