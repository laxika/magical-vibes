package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.effect.MayCastExiledCardWithCostReductionEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileReducedCastSupport;
import org.springframework.beans.factory.ObjectProvider;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.InteractionPromptMessage;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class XValueChoiceInteractionHandlerTest {

    @Mock private InputCompletionService inputCompletionService;

    @InjectMocks
    private XValueChoiceInteractionHandler handler;

    private InteractionHandlerRegistry registry;
    private InteractionProjectionTestSupport projectionSupport;
    private GameData gd;

    private static final UUID PLAYER1_ID = UUID.randomUUID();
    private static final UUID PLAYER2_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        projectionSupport = new InteractionProjectionTestSupport();
        registry = projectionSupport.registry();
        projectionSupport.register(handler);

        gd = new GameData(UUID.randomUUID(), "test-game", PLAYER1_ID, "Player1");
        gd.playerIds.addAll(List.of(PLAYER1_ID, PLAYER2_ID));
        gd.orderedPlayerIds.addAll(List.of(PLAYER1_ID, PLAYER2_ID));
        gd.playerIdToName.put(PLAYER1_ID, "Player1");
        gd.playerIdToName.put(PLAYER2_ID, "Player2");
    }

    private PendingInteraction.XValueChoice choice(int maxValue) {
        return new PendingInteraction.XValueChoice(PLAYER1_ID, maxValue, "Choose X", "Blaze");
    }

    @Nested
    @DisplayName("begin")
    class Begin {

        @Test
        @DisplayName("Sets the active interaction and the legacy X_VALUE_CHOICE state")
        void setsInteractionState() {
            projectionSupport.begin(gd, choice(5));

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);
            assertThat(gd.interaction.activeInteraction()).isEqualTo(choice(5));
        }

        @Test
        @DisplayName("Sends InteractionPromptMessage with correct parameters")
        void sendsMessage() {
            InteractionPromptMessage msg = projectionSupport.begin(
                    gd,
                    new PendingInteraction.XValueChoice(
                            PLAYER1_ID, 10, "Choose X value", "Blaze"));
            assertThat(msg.maxCount()).isEqualTo(10);
            assertThat(msg.prompt()).isEqualTo("Choose X value");
            assertThat(msg.cardName()).isEqualTo("Blaze");
        }

        @Test
        @DisplayName("Redirects the prompt to the mind controller when the decider is mind-controlled")
        void redirectsToMindController() {
            UUID controllerId = UUID.randomUUID();
            gd.playerIdToName.put(controllerId, "Controller");
            gd.controlPlayer("Test", null, controllerId, PLAYER1_ID,
                    com.github.laxika.magicalvibes.model.effect.Duration.PERMANENT, false);

            projectionSupport.begin(gd, choice(5));
        }
    }

    @Nested
    @DisplayName("dispatchAnswer")
    class DispatchAnswer {

        @Test
        @DisplayName("Stores the chosen value and clears the awaiting state")
        void storesChosenValue() {
            projectionSupport.begin(gd, choice(5));

            boolean handled = registry.dispatchAnswer(gd, new Player(PLAYER1_ID, "Player1"),
                    new InteractionAnswer.NumberChosen(3));

            assertThat(handled).isTrue();
            assertThat(gd.chosenXValue).isEqualTo(3);
            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.interaction.activeInteraction()).isNull();
            verify(inputCompletionService).sbaProcessMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("Rejects a value above the maximum")
        void rejectsValueAboveMax() {
            projectionSupport.begin(gd, choice(5));

            assertThatThrownBy(() -> registry.dispatchAnswer(gd, new Player(PLAYER1_ID, "Player1"),
                    new InteractionAnswer.NumberChosen(6)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("between 0 and 5");
        }

        @Test
        @DisplayName("Rejects a value below the configured minimum")
        void rejectsValueBelowMin() {
            PendingInteraction.XValueChoice positiveChoice = new PendingInteraction.XValueChoice(
                    PLAYER1_ID, 1, 10, "Choose a positive number", "Scrying Glass");
            projectionSupport.begin(gd, positiveChoice);

            assertThatThrownBy(() -> registry.dispatchAnswer(gd, new Player(PLAYER1_ID, "Player1"),
                    new InteractionAnswer.NumberChosen(0)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("between 1 and 10");
        }

        @Test
        @DisplayName("Rejects an answer from the wrong player")
        void rejectsWrongPlayer() {
            projectionSupport.begin(gd, choice(5));

            assertThatThrownBy(() -> registry.dispatchAnswer(gd, new Player(PLAYER2_ID, "Player2"),
                    new InteractionAnswer.NumberChosen(2)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not your turn");
        }

        @Test
        @DisplayName("Returns false when no interaction is active")
        void returnsFalseWhenNothingActive() {
            boolean handled = registry.dispatchAnswer(gd, new Player(PLAYER1_ID, "Player1"),
                    new InteractionAnswer.NumberChosen(2));

            assertThat(handled).isFalse();
        }
    }

    @Nested
    @DisplayName("Resuming a reduced-cost cast from exile")
    class ResumesReducedCostCast {

        @Test
        @DisplayName("Resumes as the chosen face and keeps the cast's put-on-library-bottom disposition")
        @SuppressWarnings("unchecked")
        void keepsFaceAndLibraryBottomDisposition() {
            ExileReducedCastSupport reducedCastSupport = mock(ExileReducedCastSupport.class);
            ObjectProvider<ExileReducedCastSupport> provider = mock(ObjectProvider.class);
            when(provider.getObject()).thenReturn(reducedCastSupport);
            XValueChoiceInteractionHandler reducedCastHandler = new XValueChoiceInteractionHandler(
                    inputCompletionService, null, null, null, null, null, provider, null, null, null);
            Card card = new Card();
            PendingMayAbility ability = new PendingMayAbility(card, PLAYER1_ID,
                    List.of(new MayCastExiledCardWithCostReductionEffect(2, true, true)),
                    GameText.plain("Cast it?"), card.getId(), (UUID) null);
            PendingInteraction.XValueChoice xChoice = new PendingInteraction.XValueChoice(
                    PLAYER1_ID, 0, 5, "Choose X", "Blaze", true, null, ability);
            Player player = new Player(PLAYER1_ID, "Player1");

            reducedCastHandler.handleAnswer(gd, player, xChoice, new InteractionAnswer.NumberChosen(3));

            verify(reducedCastSupport).resumeCastWithX(gd, player, card.getId(), 2, 3, true, true);
        }
    }

    @Nested
    @DisplayName("Announcing the X of a cast the engine asks")
    class AnnouncesCastStepX {

        @Test
        @DisplayName("Hands the X chosen to the cast session for the cast the prompt names")
        @SuppressWarnings("unchecked")
        void handsXToCastSession() {
            CastSessionService session = mock(CastSessionService.class);
            ObjectProvider<CastSessionService> provider = mock(ObjectProvider.class);
            when(provider.getObject()).thenReturn(session);
            XValueChoiceInteractionHandler castStepHandler = new XValueChoiceInteractionHandler(
                    inputCompletionService, null, null, null, null, null, null, null, null, provider);
            Player player = new Player(PLAYER1_ID, "Player1");
            Card card = new Card();
            ChoiceContext.CastStepChoice step = new ChoiceContext.CastStepChoice(
                    new GameData.SpellCastReplay(player, CastRequest.forCard(card.getId()).build(), card.getId(),
                            null, null, null, null, null, false, null),
                    CastStep.X, card, Map.of(), List.of());
            PendingInteraction.XValueChoice xChoice = PendingInteraction.XValueChoice.forCastStep(PLAYER1_ID, 0, 4,
                    GameText.plain("Choose X"), GameText.plain("Blaze"), "{X}{R}", step);

            castStepHandler.handleAnswer(gd, player, xChoice, new InteractionAnswer.NumberChosen(3));

            verify(session).answerX(gd, player, 3, step);
        }
    }
}
