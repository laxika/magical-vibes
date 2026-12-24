package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Cloudshift;
import com.github.laxika.magicalvibes.cards.r.RealityRipple;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AirNomadStudent.class, Cloudshift.class, RealityRipple.class})
class AirNomadStudentTest extends BaseCardTest {

    private Permanent addStudent() {
        Permanent student = harness.addToBattlefieldAndReturn(player1, new AirNomadStudent());
        student.setSummoningSick(false);
        return student;
    }

    private void advanceToEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.END_STEP);
    }

    @Test
    @DisplayName("Puts a +1/+1 counter on itself at its controller's end step if it did not attack")
    void putsCounterWhenItDidNotAttack() {
        Permanent student = addStudent();

        advanceToEndStep(player1);
        harness.passBothPriorities();

        assertThat(student.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not put a counter on itself when it attacked this turn")
    void doesNotPutCounterWhenItAttacked() {
        Permanent student = addStudent();
        CombatHistoryFixtures.creatureAttacked(gd, student);

        advanceToEndStep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(student.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Triggers only during its controller's end step")
    void triggersOnlyDuringItsControllersEndStep() {
        Permanent student = addStudent();

        advanceToEndStep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(student.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A summoning-sick Student still gets its end-step counter")
    void putsCounterOnStudentThatEnteredThisTurn() {
        Permanent student = harness.enterBattlefieldAndReturn(player1, new AirNomadStudent());

        advanceToEndStep(player1);
        harness.passBothPriorities();

        assertThat(student.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Each Student checks its own attack history and puts counters only on itself")
    void checksEachStudentsAttackHistorySeparately() {
        Permanent firstStudent = addStudent();
        Permanent secondStudent = addStudent();
        Permanent attackingStudent = addStudent();
        CombatHistoryFixtures.creatureAttacked(gd, attackingStudent);

        advanceToEndStep(player1);

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(firstStudent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(secondStudent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(attackingStudent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A Student entering after the end step begins does not get another Student's counter")
    void studentEnteringDuringEndStepDoesNotTrigger() {
        Permanent originalStudent = addStudent();
        advanceToEndStep(player1);

        Permanent lateStudent = harness.enterBattlefieldAndReturn(player1, new AirNomadStudent());

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(originalStudent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(lateStudent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A Student declared as an attacker gets no counter that turn but gets one on its controller's next turn")
    void attackOnlyCountsForTheTurnItHappened() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLife(player2, 20);
        Permanent student = addStudent();
        declareAttackers(List.of(0));

        advanceToEndStep(player1);

        harness.assertLife(player2, 18);
        assertThat(gd.stack).isEmpty();
        assertThat(student.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        advanceToNextEndStepOfPlayer1WithoutAttacking();
        harness.passBothPriorities();

        assertThat(student.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A Student that attacked and then phased out gets a counter on the turn it phases in if it doesn't attack")
    void attackIsForgottenWhilePhasedOut() {
        harness.setHand(player2, List.of());
        Permanent student = addStudent();
        declareAttackers(List.of(0));
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new RealityRipple()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, student.getId());
        harness.assertNotOnBattlefield(player1, "Air Nomad Student");

        advanceToNextEndStepOfPlayer1WithoutAttacking();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Air Nomad Student");
        assertThat(student.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A Student exiled and returned after attacking is a new object that didn't attack, so it gets a counter")
    void returnedStudentHasNotAttacked() {
        Permanent student = addStudent();
        declareAttackers(List.of(0));
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        castCloudshift(student);

        advanceToEndStep(player1);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Air Nomad Student").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("A Student exiled and returned in response to its trigger does not get the counter")
    void returnedStudentDoesNotGetTheOldObjectsCounter() {
        Permanent student = addStudent();
        advanceToEndStep(player1);
        assertThat(gd.stack).hasSize(1);

        castCloudshift(student);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Air Nomad Student").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isZero();
    }

    private void castCloudshift(Permanent target) {
        harness.setHand(player1, List.of(new Cloudshift()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    private void advanceToNextEndStepOfPlayer1WithoutAttacking() {
        harness.passUntil(player2, TurnStep.END_STEP);
        harness.withAutoStop(TurnStep.END_STEP,
                () -> harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP));
    }
}
