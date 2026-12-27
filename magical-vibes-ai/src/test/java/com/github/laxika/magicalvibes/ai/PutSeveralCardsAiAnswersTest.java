package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.ai.simulation.GameSimulator;
import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.n.NissaOfShadowedBoughs;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.u.UginTheSpiritDragon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
@DisplayName("The AI answers a put of several cards from its hand, or of a card from its hand or graveyard, to the end")
class PutSeveralCardsAiAnswersTest {

    private GameTestHarness harness;
    private GameData gd;
    private Player ai;

    @BeforeEach
    void mainPhase() {
        harness = new GameTestHarness();
        gd = harness.getGameData();
        ai = harness.getPlayer1();
        harness.skipMulligan();
        harness.setHand(harness.getPlayer2(), List.of());
        harness.forceActivePlayer(ai);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(HandCardPromptAiAnswersTest.Difficulty.class)
    @DisplayName("Each AI picks its most valuable permanent cards until it may pick no more")
    void picksTheBestCardsUpToTheLimit(HandCardPromptAiAnswersTest.Difficulty difficulty) {
        uginPutsSevenOfNineCards();
        harness.passBothPriorities();

        answerUntilDone(difficulty, 7);

        assertOnlyTheLeastValuableStayInHand();
    }

    @Test
    @DisplayName("A simulated player picks its most valuable permanent cards until it may pick no more")
    void simulatedPlayerPicksTheBestCardsUpToTheLimit() {
        uginPutsSevenOfNineCards();
        GameSimulator simulator = HeadlessSimulationContext.getSimulator();

        simulator.applyAction(gd, ai.getId(), new SimulationAction.PassPriority());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertOnlyTheLeastValuableStayInHand();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(HandCardPromptAiAnswersTest.Difficulty.class)
    @DisplayName("Each AI takes the most valuable creature card of its hand and graveyard together")
    void takesTheBestCardOfBothZones(HandCardPromptAiAnswersTest.Difficulty difficulty) {
        nissaPutsACreatureOfEitherZone();
        harness.passBothPriorities();

        answerUntilDone(difficulty, 1);

        assertAngelLeftTheGraveyard();
    }

    @Test
    @DisplayName("A simulated player takes the most valuable creature card of its hand and graveyard together")
    void simulatedPlayerTakesTheBestCardOfBothZones() {
        nissaPutsACreatureOfEitherZone();
        GameSimulator simulator = HeadlessSimulationContext.getSimulator();

        simulator.applyAction(gd, ai.getId(), new SimulationAction.PassPriority());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertAngelLeftTheGraveyard();
    }

    private void uginPutsSevenOfNineCards() {
        harness.setHand(ai, List.of(new GrizzlyBears(), new SerraAngel(), new GrizzlyBears(), new HillGiant(),
                new SerraAngel(), new HillGiant(), new SerraAngel(), new HillGiant(), new SerraAngel()));
        harness.setLibrary(ai, Stream.generate(Forest::new).limit(8).map(Card.class::cast).toList());
        ready(new UginTheSpiritDragon(), 10);
        harness.activateAbility(ai, 0, 2, null, null);
    }

    private void nissaPutsACreatureOfEitherZone() {
        harness.setHand(ai, List.of(new GrizzlyBears(), new HillGiant()));
        harness.setGraveyard(ai, List.of(new GrizzlyBears(), new SerraAngel()));
        ready(new NissaOfShadowedBoughs(), 5);
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(ai, new Forest());
        }
        harness.activateAbility(ai, 0, 1, null, null);
    }

    private void ready(Card planeswalker, int loyalty) {
        Permanent permanent = harness.addToBattlefieldAndReturn(ai, planeswalker);
        permanent.setCounterCount(CounterType.LOYALTY, loyalty);
        permanent.setSummoningSick(false);
    }

    private void answerUntilDone(HandCardPromptAiAnswersTest.Difficulty difficulty, int answers) {
        AiDecisionEngine engine = HandCardPromptAiAnswersTest.engine(difficulty, harness, ai, harness.getGameService());
        for (int i = 0; i < answers; i++) {
            assertThat(gd.interaction.isAwaitingInput()).isTrue();
            engine.handleEvent(AiDecisionKind.INTERACTION);
        }
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void assertOnlyTheLeastValuableStayInHand() {
        assertThat(gd.playerHands.get(ai.getId())).extracting(Card::getName)
                .filteredOn(name -> !name.equals("Forest"))
                .containsExactly("Grizzly Bears", "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(ai.getId())).extracting(permanent -> permanent.getCard().getName())
                .containsExactlyInAnyOrder("Serra Angel", "Serra Angel", "Serra Angel", "Serra Angel",
                        "Hill Giant", "Hill Giant", "Hill Giant");
    }

    private void assertAngelLeftTheGraveyard() {
        assertThat(gd.playerGraveyards.get(ai.getId())).extracting(Card::getName).doesNotContain("Serra Angel");
        assertThat(gd.playerBattlefields.get(ai.getId())).extracting(permanent -> permanent.getCard().getName())
                .contains("Serra Angel");
    }
}
