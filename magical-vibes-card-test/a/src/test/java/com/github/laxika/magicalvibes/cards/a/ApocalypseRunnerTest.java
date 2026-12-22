package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ApocalypseRunner.class, GrizzlyBears.class, HillGiant.class})
class ApocalypseRunnerTest extends BaseCardTest {

    @Test
    @DisplayName("Grants lifelink and unblockable to a qualifying creature")
    void grantsLifelinkAndUnblockable() {
        Permanent runner = addCreatureReady(player1, new ApocalypseRunner());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, bears, Keyword.LIFELINK)).isTrue();
        assertThat(gqs.hasCantBeBlocked(gd, bears)).isTrue();
        assertThat(runner.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Temporary abilities wear off at cleanup")
    void temporaryAbilitiesWearOff() {
        addCreatureReady(player1, new ApocalypseRunner());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, bears, Keyword.LIFELINK)).isFalse();
        assertThat(gqs.hasCantBeBlocked(gd, bears)).isFalse();
    }

    @Test
    @DisplayName("Only targets creatures you control with power 2 or less")
    void rejectsIllegalTargets() {
        addCreatureReady(player1, new ApocalypseRunner());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, opponentCreature.getId()))
                .isInstanceOf(IllegalStateException.class);

        Permanent largeCreature = addCreatureReady(player1, new HillGiant());
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, largeCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Crew 3 animates Apocalypse Runner and taps the crew")
    void crewAnimatesVehicleAndTapsCrew() {
        Permanent runner = addCreatureReady(player1, new ApocalypseRunner());
        Permanent crew = addCreatureReady(player1, new HillGiant());

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, runner)).isTrue();
        assertThat(crew.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The target can't be declared blocked")
    void targetCannotBeBlockedInCombat() {
        addCreatureReady(player1, new ApocalypseRunner());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new HillGiant());

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();
        bears.setAttacking(true);
        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked");
    }

    @Test
    @DisplayName("The target's combat damage gains its controller life")
    void targetGainsLifeFromCombatDamage() {
        addCreatureReady(player1, new ApocalypseRunner());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();
        declareAttackers(List.of(1));
        resolveCombat();

        harness.assertLife(player1, 22);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("An already blocked target stays blocked but still gains lifelink")
    void alreadyBlockedTargetStaysBlocked() {
        addCreatureReady(player1, new ApocalypseRunner());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent blocker = addCreatureReady(player2, new HillGiant());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        bears.setAttacking(true);
        prepareDeclareBlockers();
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1))));

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            harness.activateAbility(player1, 0, null, bears.getId());
            harness.passBothPriorities();
        });

        assertThat(gqs.hasCantBeBlocked(gd, bears)).isTrue();
        assertThat(blocker.isBlocking()).isTrue();

        resolveCombat();

        harness.assertLife(player1, 22);
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A summoning-sick Runner can't use its tap ability once it is crewed")
    void crewedSummoningSickRunnerCannotUseTapAbility() {
        Permanent runner = harness.addToBattlefieldAndReturn(player1, new ApocalypseRunner());
        runner.setSummoningSick(true);
        addCreatureReady(player1, new HillGiant());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, runner)).isTrue();

        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");
        assertThat(runner.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A target whose power rises above 2 before resolution gets neither benefit")
    void targetBecomingTooPowerfulBeforeResolutionGetsNeitherBenefit() {
        addCreatureReady(player1, new ApocalypseRunner());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, bears.getId());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, bears, Keyword.LIFELINK)).isFalse();
        assertThat(gqs.hasCantBeBlocked(gd, bears)).isFalse();
    }

    @Test
    @DisplayName("Raising the target's power above 2 after resolution leaves both benefits")
    void powerIncreasingAfterResolutionDoesNotRemoveBenefits() {
        addCreatureReady(player1, new ApocalypseRunner());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        assertThat(gqs.hasKeyword(gd, bears, Keyword.LIFELINK)).isTrue();
        assertThat(gqs.hasCantBeBlocked(gd, bears)).isTrue();
    }

    @Test
    @DisplayName("An uncrewed Runner can use its tap ability the turn it enters")
    void noncreatureVehicleCanUseTapAbilityWhileSummoningSick() {
        Permanent runner = harness.addToBattlefieldAndReturn(player1, new ApocalypseRunner());
        runner.setSummoningSick(true);
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();

        assertThat(runner.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.LIFELINK)).isTrue();
        assertThat(gqs.hasCantBeBlocked(gd, bears)).isTrue();
    }

    @Test
    @DisplayName("A summoning-sick creature can crew it, and it stops being a creature at end of turn")
    void summoningSickCreatureCanCrewAndAnimationEndsAtCleanup() {
        Permanent runner = addCreatureReady(player1, new ApocalypseRunner());
        Permanent crew = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        crew.setSummoningSick(true);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(crew.isTapped()).isTrue();
        assertThat(runner.isTapped()).isFalse();
        assertThat(gqs.isCreature(gd, runner)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, runner)).isFalse();
    }

    @Test
    @DisplayName("Creatures with total power less than 3 can't crew it")
    void cannotCrewWithInsufficientPower() {
        Permanent runner = addCreatureReady(player1, new ApocalypseRunner());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(bears.isTapped()).isFalse();
        assertThat(gqs.isCreature(gd, runner)).isFalse();
    }
}
