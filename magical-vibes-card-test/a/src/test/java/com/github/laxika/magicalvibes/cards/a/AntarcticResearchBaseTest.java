package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.ErdwalIlluminator;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IchorElixir;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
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
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AntarcticResearchBase.class, ErdwalIlluminator.class, GrizzlyBears.class, IchorElixir.class})
class AntarcticResearchBaseTest extends BaseCardTest {

    private PlanechaseService planar;
    private PlanarObject source;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        source = new PlanarObject(new AntarcticResearchBase(), gd.nextTimestamp());
        gd.planechase.faceUp.add(source);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Planeswalking to the plane and the beginning of your upkeep each create a Clue")
    void planeswalkingToAndUpkeepCreateClues() {
        triggerPlaneswalkTo();
        assertThat(findPermanents(player1, "Clue")).hasSize(1);

        harness.forceStep(TurnStep.UPKEEP);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(StepTriggerService.class)
                .handleUpkeepTriggers(gd));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Clue")).hasSize(2);
    }

    @Test
    @DisplayName("Chaos targets only a creature you control, counts only your artifacts and makes the target a Plant")
    void chaosCountersAndMakesAControlledCreatureAPlantUsingControlledArtifacts() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new IchorElixir());
        harness.addToBattlefield(player1, new IchorElixir());
        harness.addToBattlefield(player2, new IchorElixir());

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.beginTriggerChoices();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).contains(target.getId()).doesNotContain(opposingCreature.getId());

        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.hasEffectiveSubtype(gd, target, CardSubtype.PLANT)).isTrue();
    }

    @Test
    @DisplayName("During the opponent's upkeep the opponent, as the planar controller, investigates")
    void opponentInvestigatesDuringTheirUpkeep() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);

        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(StepTriggerService.class)
                .handleUpkeepTriggers(gd));
        harness.passBothPriorities();

        assertThat(findPermanents(player2, "Clue")).hasSize(1);
        assertThat(findPermanents(player1, "Clue")).isEmpty();
    }

    @Test
    @DisplayName("The plane's Clue counts as investigating for abilities that trigger on it")
    void creatingTheClueIsInvestigating() {
        harness.addToBattlefield(player1, new ErdwalIlluminator());

        triggerPlaneswalkTo();
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Clue")).hasSize(2);
    }

    @Test
    @DisplayName("With no artifacts, chaos puts no counters but still makes the target a Plant that keeps its other types")
    void chaosWithoutArtifactsStillMakesTheTargetAPlant() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new IchorElixir());

        triggerChaosTargeting(target);
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.hasEffectiveSubtype(gd, target, CardSubtype.PLANT)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, target, CardSubtype.BEAR)).isTrue();
    }

    @Test
    @DisplayName("Chaos counts the artifacts you control as it resolves")
    void chaosCountsArtifactsOnResolution() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        triggerChaosTargeting(target);
        harness.addToBattlefield(player1, new IchorElixir());
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The Plant type and the counters last past the end of the turn")
    void plantTypeLastsPastTheTurn() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new IchorElixir());

        triggerChaosTargeting(target);
        harness.passBothPriorities();
        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasEffectiveSubtype(gd, target, CardSubtype.PLANT)).isTrue();
    }

    @Test
    @DisplayName("Chaos does nothing when you control no creature to target")
    void chaosWithoutALegalTargetIsRemoved() {
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new IchorElixir());

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.beginTriggerChoices();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(opposingCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.hasEffectiveSubtype(gd, opposingCreature, CardSubtype.PLANT)).isFalse();
    }

    private void triggerChaosTargeting(Permanent target) {
        harness.inMutationScope(() -> planar.chaos(gd));
        harness.beginTriggerChoices();
        harness.handlePermanentChosen(player1, target.getId());
    }

    private void triggerPlaneswalkTo() {
        harness.inMutationScope(() -> planar.trigger(gd, source,
                Triggers.planeswalkToThis(), player1.getId()));
        harness.passBothPriorities();
    }
}
