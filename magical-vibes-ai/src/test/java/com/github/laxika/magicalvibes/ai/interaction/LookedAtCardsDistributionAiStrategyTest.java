package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class LookedAtCardsDistributionAiStrategyTest {

    private final UUID playerId = UUID.randomUUID();
    private final GameData gameData = new GameData(UUID.randomUUID(), "test", playerId, "AI");
    private final AiGameActions actions = mock(AiGameActions.class);
    private final AiInteractionContext context = new AiInteractionContext(
            gameData, gameData.id, playerId, null, actions);

    @Test
    @DisplayName("Keeps the most expensive spell, puts the next on top and the land on the bottom")
    void handThenTopThenBottom() throws Exception {
        Card land = card(CardType.LAND, null);
        Card cheap = card(CardType.CREATURE, "{G}");
        Card expensive = card(CardType.SORCERY, "{3}{U}");
        var choice = new PendingInteraction.LookedAtCardsDistribution(playerId, List.of(land, cheap, expensive),
                List.of(LookDestination.HAND, LookDestination.TOP_OF_LIBRARY, LookDestination.BOTTOM_OF_LIBRARY));

        AiInteractionStrategies.forInteraction(choice).answer(choice, context);

        verify(actions).answerInteraction(new InteractionAnswer.CardDistribution(List.of(2, 1, 0)));
    }

    @Test
    @DisplayName("Exiles the second-best card to play it this turn rather than burying it")
    void exilePreferredOverBottom() throws Exception {
        Card land = card(CardType.LAND, null);
        Card cheap = card(CardType.CREATURE, "{G}");
        Card expensive = card(CardType.SORCERY, "{3}{U}");
        var choice = new PendingInteraction.LookedAtCardsDistribution(playerId, List.of(land, cheap, expensive),
                List.of(LookDestination.HAND, LookDestination.BOTTOM_OF_LIBRARY, LookDestination.EXILE));

        AiInteractionStrategies.forInteraction(choice).answer(choice, context);

        verify(actions).answerInteraction(new InteractionAnswer.CardDistribution(List.of(2, 0, 1)));
    }

    @Test
    @DisplayName("Does not answer another player's distribution")
    void doesNotAnswerForAnotherPlayer() throws Exception {
        var choice = new PendingInteraction.LookedAtCardsDistribution(UUID.randomUUID(),
                List.of(new Card(), new Card()), List.of(LookDestination.HAND, LookDestination.GRAVEYARD));

        AiInteractionStrategies.forInteraction(choice).answer(choice, context);

        verifyNoInteractions(actions);
    }

    private static Card card(CardType type, String manaCost) {
        Card card = new Card();
        card.setType(type);
        if (manaCost != null) {
            card.setManaCost(manaCost);
        }
        return card;
    }
}
