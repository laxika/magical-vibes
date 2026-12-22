package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarDieResult;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.service.turn.StepTriggerService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AcademyAtTolariaWest.class, Island.class})
class AcademyAtTolariaWestTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(new AcademyAtTolariaWest(), gd.nextTimestamp()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Draws seven cards at your end step if you have no cards in hand")
    void drawsSevenAtYourEndStepWithAnEmptyHand() {
        harness.setHand(player1, List.of());
        int before = gd.playerHands.get(player1.getId()).size();

        StepTriggerService steps = GameTestEngineContext.get().getBean(StepTriggerService.class);
        harness.inMutationScope(() -> steps.handleEndStepTriggers(gd));
        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(before + 7);
    }

    @Test
    @DisplayName("Does not trigger at your end step if you have a card in hand")
    void doesNotTriggerAtYourEndStepWithCardsInHand() {
        harness.setHand(player1, List.of(new Island()));

        StepTriggerService steps = GameTestEngineContext.get().getBean(StepTriggerService.class);
        harness.inMutationScope(() -> steps.handleEndStepTriggers(gd));

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Chaos makes you discard your entire hand")
    void chaosDiscardsYourEntireHand() {
        harness.setHand(player1, List.of(new Island(), new Island()));

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Draws nothing if you have a card in hand as the end step ability resolves")
    void doesNotDrawIfHandIsNoLongerEmptyAtResolution() {
        harness.setHand(player1, List.of());
        StepTriggerService steps = GameTestEngineContext.get().getBean(StepTriggerService.class);
        harness.inMutationScope(() -> steps.handleEndStepTriggers(gd));
        assertThat(gd.stack).hasSize(1);
        Island drawnInResponse = new Island();
        harness.setHand(player1, List.of(drawnInResponse));
        int librarySize = gd.playerDecks.get(player1.getId()).size();

        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnInResponse);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(librarySize);
    }

    @Test
    @DisplayName("On another player's turn, that player controls the plane and draws at their end step")
    void drawsForTheNewActivePlayerAtTheirEndStep() {
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of());
        Island otherPlayersCard = new Island();
        harness.setHand(player1, List.of(otherPlayersCard));
        StepTriggerService steps = GameTestEngineContext.get().getBean(StepTriggerService.class);

        harness.inMutationScope(() -> steps.handleEndStepTriggers(gd));
        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(7);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(otherPlayersCard);
    }

    @Test
    @DisplayName("Does not trigger for a nonactive player's empty hand")
    void doesNotTriggerForNonactivePlayersEmptyHand() {
        harness.setHand(player1, List.of(new Island()));
        harness.setHand(player2, List.of());

        StepTriggerService steps = GameTestEngineContext.get().getBean(StepTriggerService.class);
        harness.inMutationScope(() -> steps.handleEndStepTriggers(gd));

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Chaos discards the hand its controller has as it resolves and leaves the opponent's hand alone")
    void chaosDiscardsOnlyItsControllersHandAtResolution() {
        Island opponentsCard = new Island();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(opponentsCard));
        harness.inMutationScope(() -> planar.chaos(gd));
        assertThat(gd.stack).hasSize(1);
        Island gainedInResponse = new Island();
        harness.setHand(player1, List.of(gainedInResponse));

        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(gainedInResponse);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(opponentsCard);
        assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(opponentsCard);
    }

    @Test
    @DisplayName("Discarding your hand to a chaos roll lets the end step ability draw seven that turn")
    void chaosRollEnablesTheEndStepDrawInTheSameTurn() {
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        Island first = new Island();
        Island second = new Island();
        harness.setHand(player1, List.of(first, second));

        harness.inMutationScope(() -> planar.completeRoll(gd, player1.getId(), PlanarDieResult.CHAOS));
        assertThat(gd.stack).hasSize(1);
        harness.passUntil(player1, TurnStep.END_STEP);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(first, second);
        assertThat(gd.stack).hasSize(1);

        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(7);
    }

    @Test
    @DisplayName("The end step ability still draws seven after the plane is no longer face up")
    void endStepAbilityStillResolvesAfterLeavingThePlane() {
        harness.setHand(player1, List.of());
        StepTriggerService steps = GameTestEngineContext.get().getBean(StepTriggerService.class);
        harness.inMutationScope(() -> steps.handleEndStepTriggers(gd));
        assertThat(gd.stack).hasSize(1);
        gd.planechase.faceUp.clear();

        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(7);
    }
}
