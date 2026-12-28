package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.SearchForTomorrow;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.service.turn.StepTriggerService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExiledCards;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AmysHome.class, Forest.class, GrizzlyBears.class, Ornithopter.class, SearchForTomorrow.class})
class AmysHomeTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(new AmysHome(), gd.nextTimestamp()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Planeswalking to the plane may exile a nonland card with time counters equal to its mana value")
    void planeswalkingToAmyHomeMayExileANonlandCardWithManaValueTimeCounters() {
        Forest forest = new Forest();
        GrizzlyBears card = new GrizzlyBears();
        harness.setHand(player1, List.of(forest, card));

        PlanarObject plane = gd.planechase.faceUp.getFirst();
        harness.inMutationScope(() -> planar.trigger(
                gd, plane, Triggers.planeswalkToThis(), player1.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.ExileFromHandChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ExileFromHandChoice.class);
        assertThat(choice.validIndices()).containsExactly(1);
        harness.handleCardChosen(player1, 1);

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(card);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 2);
    }

    @Test
    @DisplayName("The upkeep ability may exile a nonland card with time counters equal to its mana value")
    void upkeepMayExileANonlandCardWithManaValueTimeCounters() {
        Forest forest = new Forest();
        GrizzlyBears card = new GrizzlyBears();
        harness.setHand(player1, List.of(forest, card));

        StepTriggerService steps = GameTestEngineContext.get().getBean(StepTriggerService.class);
        harness.inMutationScope(() -> steps.handleUpkeepTriggers(gd));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.ExileFromHandChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ExileFromHandChoice.class);
        assertThat(choice.validIndices()).containsExactly(1);
        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(card);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 2);
    }

    @Test
    @DisplayName("Chaos time travels across suspended cards and controlled permanents with time counters")
    void chaosEnsuesTimeTravelsAcrossSuspendedCardsAndControlledTimeCounters() {
        GrizzlyBears suspendedCard = new GrizzlyBears();
        harness.setExile(player1, List.of(suspendedCard));
        gd.setExiledCardCounters(suspendedCard.getId(), CounterType.TIME, 2);
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        permanent.setCounterCount(CounterType.TIME, 1);

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();
        harness.handleListChoice(player1, "REMOVE");
        harness.handleListChoice(player1, "ADD");

        assertThat(permanent.getCounterCount(CounterType.TIME)).isZero();
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(suspendedCard.getId(), 3);
    }

    @Test
    @DisplayName("Declining the upkeep ability keeps the card in hand")
    void decliningTheUpkeepAbilityExilesNothing() {
        GrizzlyBears card = new GrizzlyBears();
        harness.setHand(player1, List.of(card));

        beginUpkeep();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).contains(card);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).isEmpty();
    }

    @Test
    @DisplayName("During the opponent's upkeep the opponent, as the planar controller, may exile a card from their hand")
    void opponentControlsTheUpkeepAbilityDuringTheirUpkeep() {
        GrizzlyBears mine = new GrizzlyBears();
        GrizzlyBears theirs = new GrizzlyBears();
        harness.setHand(player1, List.of(mine));
        harness.setHand(player2, List.of(theirs));
        harness.forceActivePlayer(player2);

        beginUpkeep();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(theirs);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(theirs.getId(), 2);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(mine);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A card with mana value 0 is exiled without time counters and isn't suspended")
    void manaValueZeroCardIsExiledButNotSuspended() {
        Ornithopter card = new Ornithopter();
        harness.setHand(player1, List.of(card));

        beginUpkeep();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(card);
        assertThat(gd.isSuspended(card.getId())).isFalse();
    }

    @Test
    @DisplayName("A card with printed suspend gets time counters equal to its mana value, not its suspend number")
    void printedSuspendCardGetsManaValueCounters() {
        SearchForTomorrow card = new SearchForTomorrow();
        harness.setHand(player1, List.of(card));

        beginUpkeep();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(card.getId(), 3);
        assertThat(gd.isSuspended(card.getId())).isTrue();
    }

    @Test
    @DisplayName("Removing the last time counter with chaos lets the owner cast the suspended creature with haste")
    void chaosRemovingTheLastCounterCastsTheSuspendedCreatureWithHaste() {
        GrizzlyBears card = new GrizzlyBears();
        harness.setExile(player1, List.of(card));
        gd.setExiledCardCounters(card.getId(), CounterType.TIME, 1);

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();
        harness.handleListChoice(player1, "REMOVE");
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        Permanent bears = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Chaos doesn't offer the opponent's suspended cards or permanents with time counters")
    void chaosIgnoresTheOpponentsObjects() {
        GrizzlyBears suspendedCard = new GrizzlyBears();
        harness.setExile(player2, List.of(suspendedCard));
        gd.setExiledCardCounters(suspendedCard.getId(), CounterType.TIME, 2);
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        permanent.setCounterCount(CounterType.TIME, 1);

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(permanent.getCounterCount(CounterType.TIME)).isEqualTo(1);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).containsEntry(suspendedCard.getId(), 2);
    }

    private void beginUpkeep() {
        StepTriggerService steps = GameTestEngineContext.get().getBean(StepTriggerService.class);
        harness.inMutationScope(() -> steps.handleUpkeepTriggers(gd));
    }
}
