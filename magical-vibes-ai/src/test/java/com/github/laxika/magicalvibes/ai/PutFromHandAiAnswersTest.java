package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.ai.simulation.GameSimulator;
import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.cards.e.ElvishPiper;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@Tag("scryfall")
@DisplayName("The AI puts its best card from its hand onto the battlefield")
class PutFromHandAiAnswersTest {

    private GameTestHarness harness;
    private GameData gd;
    private Player ai;

    @BeforeEach
    void piperAbilityOnTheStack() {
        harness = new GameTestHarness();
        gd = harness.getGameData();
        ai = harness.getPlayer1();
        harness.skipMulligan();
        harness.setHand(harness.getPlayer2(), List.of());
        harness.setHand(ai, List.of(new GrizzlyBears(), new SerraAngel(), new HillGiant()));
        harness.forceActivePlayer(ai);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addToBattlefieldAndReturn(ai, new ElvishPiper()).setSummoningSick(false);
        harness.addMana(ai, ManaColor.GREEN, 1);
        harness.activateAbility(ai, 0, null, null);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(HandCardPromptAiAnswersTest.Difficulty.class)
    @DisplayName("Each AI chooses the most valuable creature card offered")
    void choosesTheBestCard(HandCardPromptAiAnswersTest.Difficulty difficulty) {
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(ai, true);
        GameService gameService = mock(GameService.class);

        HandCardPromptAiAnswersTest.engine(difficulty, harness, ai, gameService)
                .handleEvent(AiDecisionKind.INTERACTION);

        ArgumentCaptor<InteractionAnswer> answer = ArgumentCaptor.forClass(InteractionAnswer.class);
        verify(gameService).handleInteractionAnswer(any(GameData.class), any(Player.class), answer.capture());
        assertThat(answer.getValue()).isEqualTo(new InteractionAnswer.CardIndexChosen(1));
    }

    @Test
    @DisplayName("A simulated player puts the most valuable creature card")
    void simulatedPlayerPutsTheBestCard() {
        GameSimulator simulator = HeadlessSimulationContext.getSimulator();

        simulator.applyAction(gd, ai.getId(), new SimulationAction.PassPriority());

        assertThat(gd.playerBattlefields.get(ai.getId())).extracting(permanent -> permanent.getCard().getName())
                .containsExactlyInAnyOrder("Elvish Piper", "Serra Angel");
        assertThat(gd.playerHands.get(ai.getId())).extracting(Card::getName)
                .containsExactly("Grizzly Bears", "Hill Giant");
    }
}
