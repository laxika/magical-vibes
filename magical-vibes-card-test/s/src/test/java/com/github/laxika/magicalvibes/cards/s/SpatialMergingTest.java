package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.p.Panopticon;
import com.github.laxika.magicalvibes.cards.t.TheGoldenCityOfOrazca;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SpatialMerging.class, Panopticon.class, TheGoldenCityOfOrazca.class, SolRing.class})
class SpatialMergingTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlanechase() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Planeswalks to both revealed planes, then the other revealed cards go to the bottom in the chosen order")
    void planeswalksToBothRevealedPlanesAndOrdersOtherCards() {
        SpatialMerging source = new SpatialMerging();
        Panopticon firstPlane = new Panopticon();
        Panopticon secondPlane = new Panopticon();
        SpatialMerging firstOther = new SpatialMerging();
        SpatialMerging secondOther = new SpatialMerging();
        gd.planechase.faceUp.add(new PlanarObject(source, gd.nextTimestamp()));
        gd.planechase.deck.addAll(List.of(firstPlane, firstOther, secondOther, secondPlane));

        harness.inMutationScope(() -> planar.trigger(gd, gd.planechase.faceUp.getFirst(),
                Triggers.encounterThis(), player1.getId()));
        harness.passBothPriorities();

        PendingInteraction.LibraryReorder choice =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(choice).isNotNull();
        assertThat(choice.planarDeck()).isTrue();
        assertThat(choice.cards()).containsExactly(firstOther, secondOther);
        assertThat(gd.planechase.faceUp).extracting(PlanarObject::getCard)
                .containsExactly(firstPlane, secondPlane);

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.planechase.faceUp).extracting(PlanarObject::getCard)
                .containsExactly(firstPlane, secondPlane);
        assertThat(gd.planechase.deck).containsExactly(source, secondOther, firstOther);
    }

    @Test
    @DisplayName("With only the two planes revealed nothing is ordered")
    void planeswalksImmediatelyWhenNoOtherCardsAreRevealed() {
        SpatialMerging source = new SpatialMerging();
        Panopticon firstPlane = new Panopticon();
        Panopticon secondPlane = new Panopticon();
        gd.planechase.faceUp.add(new PlanarObject(source, gd.nextTimestamp()));
        gd.planechase.deck.addAll(List.of(firstPlane, secondPlane));

        harness.inMutationScope(() -> planar.trigger(gd, gd.planechase.faceUp.getFirst(),
                Triggers.encounterThis(), player1.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.planechase.faceUp).extracting(PlanarObject::getCard)
                .containsExactly(firstPlane, secondPlane);
        assertThat(gd.planechase.deck).containsExactly(source);
    }

    @Test
    @DisplayName("Reveals past a phenomenon, stops at the second plane and triggers both planes' arrival abilities")
    void skipsOnePhenomenonStopsAtSecondPlaneAndTriggersBothArrivals() {
        SpatialMerging source = new SpatialMerging();
        SpatialMerging other = new SpatialMerging();
        Panopticon firstPlane = new Panopticon();
        Panopticon secondPlane = new Panopticon();
        Panopticon unrevealed = new Panopticon();
        int controllerHandSize = gd.playerHands.get(player1.getId()).size();
        int opponentHandSize = gd.playerHands.get(player2.getId()).size();
        gd.planechase.faceUp.add(new PlanarObject(source, gd.nextTimestamp()));
        gd.planechase.deck.addAll(List.of(other, firstPlane, secondPlane, unrevealed));

        harness.inMutationScope(() -> planar.trigger(gd, gd.planechase.faceUp.getFirst(),
                Triggers.encounterThis(), player1.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.planechase.faceUp).extracting(PlanarObject::getCard)
                .containsExactly(firstPlane, secondPlane);
        assertThat(gd.planechase.deck).containsExactly(unrevealed, source, other);
        assertThat(gd.stack).hasSize(2);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(controllerHandSize);

        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(controllerHandSize + 2);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(opponentHandSize);
        assertThat(gd.planechase.faceUp).extracting(PlanarObject::getCard)
                .containsExactly(firstPlane, secondPlane);
    }

    @Test
    @DisplayName("Arriving at an ascend plane gives the city's blessing before the arrival abilities resolve")
    void arrivingAtAscendPlaneGrantsBlessingBeforeArrivalTriggersResolve() {
        SpatialMerging source = new SpatialMerging();
        TheGoldenCityOfOrazca firstPlane = new TheGoldenCityOfOrazca();
        Panopticon secondPlane = new Panopticon();
        for (int i = 0; i < 10; i++) {
            harness.addToBattlefield(player1, new SolRing());
        }
        gd.planechase.faceUp.add(new PlanarObject(source, gd.nextTimestamp()));
        gd.planechase.deck.addAll(List.of(firstPlane, secondPlane));
        assertThat(gd.playersWithCityBlessing).doesNotContain(player1.getId());

        harness.inMutationScope(() -> planar.trigger(gd, gd.planechase.faceUp.getFirst(),
                Triggers.encounterThis(), player1.getId()));
        harness.passBothPriorities();

        assertThat(gd.planechase.faceUp).extracting(PlanarObject::getCard)
                .containsExactly(firstPlane, secondPlane);
        assertThat(gd.playersWithCityBlessing).contains(player1.getId());
        assertThat(gd.playersWithCityBlessing).doesNotContain(player2.getId());
    }

    @Test
    @DisplayName("With one plane left in the planar deck it planeswalks to that plane")
    void planeswalksToTheOnlyPlaneWhenTheDeckHoldsOne() {
        SpatialMerging source = new SpatialMerging();
        SpatialMerging other = new SpatialMerging();
        Panopticon onlyPlane = new Panopticon();
        gd.planechase.faceUp.add(new PlanarObject(source, gd.nextTimestamp()));
        gd.planechase.deck.addAll(List.of(other, onlyPlane));

        harness.inMutationScope(() -> planar.trigger(gd, gd.planechase.faceUp.getFirst(),
                Triggers.encounterThis(), player1.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.planechase.faceUp).extracting(PlanarObject::getCard).containsExactly(onlyPlane);
        assertThat(gd.planechase.deck).containsExactly(source, other);
    }
}
