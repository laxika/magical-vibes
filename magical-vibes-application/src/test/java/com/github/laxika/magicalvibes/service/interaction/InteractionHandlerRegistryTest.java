package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

@DisplayName("InteractionHandlerRegistry")
class InteractionHandlerRegistryTest {

    private final UUID decidingId = UUID.randomUUID();
    private final Player decider = new Player(decidingId, "Decider");
    private final Player bystander = new Player(UUID.randomUUID(), "Bystander");
    private final List<Player> answeredBy = new ArrayList<>();

    private InteractionHandlerRegistry registry;
    private GameData gameData;
    private PendingInteraction.ColorChoice choice;

    @BeforeEach
    void setUp() {
        registry = new InteractionHandlerRegistry(() -> mock(GameMutationCoordinator.class));
        registry.register(new RecordingHandler());
        gameData = new GameData(UUID.randomUUID(), "registry", decidingId, "Decider");
        choice = new PendingInteraction.ColorChoice(decidingId, null, null, null, List.of("RED", "GREEN"),
                "Choose a color.");
        gameData.interaction.beginInteraction(choice);
    }

    @Nested
    @DisplayName("Dispatching an answer")
    class DispatchAnswer {

        @Test
        @DisplayName("The deciding player's answer reaches the handler")
        void decidingPlayersAnswerReachesTheHandler() {
            boolean dispatched = registry.dispatchAnswer(gameData, decider,
                    new InteractionAnswer.ListOptionChosen("RED"));

            assertThat(dispatched).isTrue();
            assertThat(answeredBy).containsExactly(decider);
        }

        @Test
        @DisplayName("Another player's answer is refused before the handler runs, and the interaction stays active")
        void otherPlayersAnswerIsRefused() {
            assertThatThrownBy(() -> registry.dispatchAnswer(gameData, bystander,
                    new InteractionAnswer.ListOptionChosen("RED")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Not your turn to choose");

            assertThat(answeredBy).isEmpty();
            assertThat(gameData.interaction.activeInteraction()).isSameAs(choice);
        }

        @Test
        @DisplayName("An answer of a shape the handler doesn't take is not dispatched, whoever sends it")
        void wrongShapeIsNotDispatched() {
            boolean dispatched = registry.dispatchAnswer(gameData, bystander,
                    new InteractionAnswer.PermanentChosen(UUID.randomUUID()));

            assertThat(dispatched).isFalse();
            assertThat(answeredBy).isEmpty();
        }

        @Test
        @DisplayName("Nothing is dispatched when no interaction is active")
        void nothingActiveIsNotDispatched() {
            gameData.interaction.clearAwaitingInput();

            assertThat(registry.dispatchAnswer(gameData, decider, new InteractionAnswer.ListOptionChosen("RED")))
                    .isFalse();
            assertThat(answeredBy).isEmpty();
        }
    }

    /** A list-choice handler that only records who answered. */
    private class RecordingHandler implements InteractionHandler<PendingInteraction.ColorChoice> {

        @Override
        public Class<PendingInteraction.ColorChoice> handledType() {
            return PendingInteraction.ColorChoice.class;
        }

        @Override
        public Class<? extends InteractionAnswer> answerType() {
            return InteractionAnswer.ListOptionChosen.class;
        }

        @Override
        public void handleAnswer(GameData gameData, Player player, PendingInteraction.ColorChoice interaction,
                                 InteractionAnswer answer) {
            answeredBy.add(player);
        }
    }
}
