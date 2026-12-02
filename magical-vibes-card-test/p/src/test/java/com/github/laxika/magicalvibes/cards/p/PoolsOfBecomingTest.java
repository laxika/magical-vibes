package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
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

@CardUsed({PoolsOfBecoming.class, Panopticon.class, Forest.class})
class PoolsOfBecomingTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(new PoolsOfBecoming(), gd.nextTimestamp()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("At your end step the hand goes to the bottom of the library and that many cards are drawn")
    void endStepExchangesHandForCardsFromLibrary() {
        List<Card> hand = List.of(new Forest(), new Forest());
        List<Card> library = List.of(new Forest(), new Forest());
        harness.setHand(player1, hand);
        harness.setLibrary(player1, library);

        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(StepTriggerService.class)
                .handleEndStepTriggers(gd));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyElementsOf(library);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(hand.get(1), hand.get(0));
    }

    @Test
    @DisplayName("Chaos reveals three planar cards, triggers their chaos abilities and puts them on the bottom in the chosen order")
    void chaosRevealsThreePlanarCardsTriggersTheirChaosAbilitiesAndBottomsThemInOrder() {
        List<Card> revealed = List.of(new Panopticon(), new Panopticon(), new Panopticon());
        gd.planechase.deck.addAll(revealed);
        int handSize = gd.playerHands.get(player1.getId()).size();

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();

        PendingInteraction.LibraryReorder reorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(reorder.planarDeck()).isTrue();
        assertThat(reorder.cards()).containsExactlyElementsOf(revealed);

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(2, 1, 0)));
        assertThat(gd.planechase.deck).containsExactly(revealed.get(2), revealed.get(1), revealed.get(0));

        resolveAllTriggers();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSize + 3);
    }

    @Test
    @DisplayName("An empty hand draws nothing and asks for no order")
    void emptyHandDoesNotDrawOrRequireOrdering() {
        Card libraryCard = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(libraryCard));

        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(StepTriggerService.class)
                .handleEndStepTriggers(gd));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A lone hand card is drawn again from an otherwise empty library")
    void singleCardHandIsDrawnAgainWhenLibraryIsEmpty() {
        Card handCard = new Forest();
        harness.setHand(player1, List.of(handCard));
        harness.setLibrary(player1, List.of());

        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(StepTriggerService.class)
                .handleEndStepTriggers(gd));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(handCard);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The ordered hand is drawn again from an otherwise empty library")
    void orderedHandIsDrawnAgainWhenLibraryIsEmpty() {
        List<Card> hand = List.of(new Forest(), new Forest());
        harness.setHand(player1, hand);
        harness.setLibrary(player1, List.of());

        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(StepTriggerService.class)
                .handleEndStepTriggers(gd));
        resolveAllTriggers();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(hand.get(1), hand.get(0));
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Chaos with one planar card triggers its chaos ability without planeswalking")
    void chaosWithOnePlanarCardTriggersItWithoutPlaneswalking() {
        Card revealed = new Panopticon();
        gd.planechase.deck.add(revealed);
        int handSize = gd.playerHands.get(player1.getId()).size();

        harness.inMutationScope(() -> planar.chaos(gd));
        resolveAllTriggers();

        assertThat(gd.planechase.deck).containsExactly(revealed);
        assertThat(gd.planechase.faceUp).hasSize(1);
        assertThat(gd.planechase.faceUp.getFirst().getCard()).isInstanceOf(PoolsOfBecoming.class);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSize + 1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The controller orders the revealed cards' chaos abilities")
    void chaosLetsControllerOrderDifferentRevealedChaosAbilities() {
        List<Card> revealed = List.of(new Panopticon(), new PoolsOfBecoming(), new Panopticon());
        gd.planechase.deck.addAll(revealed);
        harness.setAutoOrderTriggers(player1, false);
        int handSize = gd.playerHands.get(player1.getId()).size();

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(0, 1, 2)));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSize);
        assertThat(gd.interaction.isAwaitingInput())
                .as("The controller must be able to order the simultaneous chaos abilities before they resolve")
                .isTrue();
    }
}
