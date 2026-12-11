package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DeadlyInsect;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AgitatorAnt.class, GrizzlyBears.class, DeadlyInsect.class})
class AgitatorAntTest extends BaseCardTest {

    @Test
    @DisplayName("Every player chooses before any counters are put, then each chosen creature gets them and is goaded")
    void everyPlayerChoosesBeforeCountersThenEachChosenCreatureIsGoaded() {
        harness.addToBattlefield(player1, new AgitatorAnt());
        Permanent player1Creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent player2Creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        advanceToEndStep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(player1Creature.getId()));

        assertThat(choice().playerId()).isEqualTo(player2.getId());
        assertThat(player1Creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.handleMultiplePermanentsChosen(player2, List.of(player2Creature.getId()));

        assertThat(player1Creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(player2Creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(als.getMustAttackRequirementCount(gd, player1Creature)).isEqualTo(1);
        assertThat(als.getMustAttackRequirementCount(gd, player2Creature)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The goad ends at the Ant's controller's next turn")
    void goadExpiresAtAgitatorControllersNextTurn() {
        harness.addToBattlefield(player1, new AgitatorAnt());
        Permanent player1Creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent player2Creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        advanceToEndStep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(player1Creature.getId()));
        harness.handleMultiplePermanentsChosen(player2, List.of(player2Creature.getId()));

        gd.rulesEvents.occur(new TurnEvent.Began(player1.getId()));

        assertThat(als.getMustAttackRequirementCount(gd, player1Creature)).isZero();
        assertThat(als.getMustAttackRequirementCount(gd, player2Creature)).isZero();
    }

    @Test
    @DisplayName("A creature with shroud can be chosen because the ability doesn't target")
    void creatureWithShroudCanBeChosenBecauseTheAbilityDoesNotTarget() {
        harness.addToBattlefield(player1, new AgitatorAnt());
        Permanent insect = harness.addToBattlefieldAndReturn(player1, new DeadlyInsect());
        harness.addToBattlefield(player2, new GrizzlyBears());

        advanceToEndStep(player1);

        assertThat(choice().validIds()).contains(insect.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(insect.getId()));
        harness.handleMultiplePermanentsChosen(player2, List.of());

        assertThat(insect.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(als.getMustAttackRequirementCount(gd, insect)).isEqualTo(1);
    }

    @Test
    @DisplayName("A player who chooses none gets no counters and no goad")
    void decliningDoesNotPutCountersOnOrGoadAnyCreature() {
        Permanent ant = harness.addToBattlefieldAndReturn(player1, new AgitatorAnt());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        advanceToEndStep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.handleMultiplePermanentsChosen(player2, List.of());

        assertThat(ant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(opponentCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(als.getMustAttackRequirementCount(gd, ant)).isZero();
        assertThat(als.getMustAttackRequirementCount(gd, opponentCreature)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Doesn't trigger at an opponent's end step")
    void doesNotTriggerAtOpponentsEndStep() {
        Permanent ant = harness.addToBattlefieldAndReturn(player1, new AgitatorAnt());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(ant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void advanceToEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();
        assertThat(choice().playerId()).isEqualTo(player1.getId());
    }

    private PendingInteraction.MultiPermanentChoice choice() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
    }
}
