package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Fireshrieker;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Memnite;
import com.github.laxika.magicalvibes.cards.s.SilverskinArmor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AutomatedAssemblyLine.class, Memnite.class, GrizzlyBears.class, Fireshrieker.class, SilverskinArmor.class})
class AutomatedAssemblyLineTest extends BaseCardTest {

    @Test
    @DisplayName("An artifact creature dealing combat damage to a player gives one energy")
    void gainsOneEnergyWhenAnArtifactCreatureDealsCombatDamage() {
        harness.addToBattlefield(player1, new AutomatedAssemblyLine());
        addAttacker(new Memnite());

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Several artifact creatures dealing combat damage at once give only one energy")
    void batchesMultipleArtifactCreatureDealersIntoOneEnergy() {
        harness.addToBattlefield(player1, new AutomatedAssemblyLine());
        addAttacker(new Memnite());
        addAttacker(new Memnite());

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A nonartifact creature dealing combat damage doesn't trigger the ability")
    void nonArtifactCreatureDoesNotTrigger() {
        harness.addToBattlefield(player1, new AutomatedAssemblyLine());
        addAttacker(new GrizzlyBears());

        resolveCombat();

        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An artifact creature attacking beside a nonartifact creature still gives one energy")
    void mixedAttackersGiveOneEnergy() {
        harness.addToBattlefield(player1, new AutomatedAssemblyLine());
        addAttacker(new GrizzlyBears());
        addAttacker(new Memnite());

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A creature that is an artifact only because of an Equipment gives energy")
    void creatureMadeAnArtifactGivesEnergy() {
        harness.addToBattlefield(player1, new AutomatedAssemblyLine());
        Permanent bears = addAttacker(new GrizzlyBears());
        harness.addToBattlefieldAndReturn(player1, new SilverskinArmor()).setAttachedTo(bears.getId());

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("An artifact creature with double strike gives one energy in each combat damage step")
    void doubleStrikeGivesTwoEnergy() {
        harness.addToBattlefield(player1, new AutomatedAssemblyLine());
        Permanent memnite = addAttacker(new Memnite());
        harness.addToBattlefieldAndReturn(player1, new Fireshrieker()).setAttachedTo(memnite.getId());

        resolveCombat();
        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertLife(player2, 18);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("A blocked artifact creature that damages only its blocker gives no energy")
    void combatDamageToCreatureDoesNotTrigger() {
        harness.addToBattlefield(player1, new AutomatedAssemblyLine());
        Permanent memnite = addAttacker(new Memnite());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(gd.playerBattlefields.get(player1.getId()).indexOf(memnite));
        blocker.addBlockingTargetId(memnite.getId());

        resolveCombat();
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Memnite");
        harness.assertLife(player2, 20);
        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("Paying three energy creates a tapped 3/3 Robot")
    void paysThreeEnergyToCreateTappedRobot() {
        Permanent assemblyLine = addAssemblyLine();
        gd.playerEnergyCounters.put(player1.getId(), 3);

        int assemblyLineIndex = gd.playerBattlefields.get(player1.getId()).indexOf(assemblyLine);
        harness.activateAbility(player1, assemblyLineIndex, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        Permanent robot = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(robot.isTapped()).isTrue();
        assertThat(gqs.getEffectivePower(gd, robot)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, robot)).isEqualTo(3);
    }

    @Test
    @DisplayName("The Robot ability can't be activated without energy")
    void cannotActivateWithoutThreeEnergyCounters() {
        Permanent assemblyLine = addAssemblyLine();

        int assemblyLineIndex = gd.playerBattlefields.get(player1.getId()).indexOf(assemblyLine);
        assertThatThrownBy(() -> harness.activateAbility(player1, assemblyLineIndex, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("three energy counters");
    }

    @Test
    @DisplayName("The Robot ability can't be activated with two energy, and the energy is kept")
    void cannotActivateWithTwoEnergyCounters() {
        Permanent assemblyLine = addAssemblyLine();
        gd.playerEnergyCounters.put(player1.getId(), 2);

        int assemblyLineIndex = gd.playerBattlefields.get(player1.getId()).indexOf(assemblyLine);
        assertThatThrownBy(() -> harness.activateAbility(player1, assemblyLineIndex, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An opponent's artifact creature dealing combat damage gives nobody energy")
    void opponentArtifactCreatureDoesNotGiveControllerEnergy() {
        harness.addToBattlefield(player1, new AutomatedAssemblyLine());
        Permanent attacker = addCreatureReady(player2, new Memnite());
        attacker.setAttacking(true);

        resolveCombat(player2);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
        assertThat(gd.playerEnergyCounters.getOrDefault(player2.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("Each Automated Assembly Line triggers once for the same combat damage")
    void eachAssemblyLineTriggersIndependently() {
        harness.addToBattlefield(player1, new AutomatedAssemblyLine());
        harness.addToBattlefield(player1, new AutomatedAssemblyLine());
        addAttacker(new Memnite());
        addAttacker(new Memnite());

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Energy is paid on activation, and a tapped Assembly Line can activate twice")
    void paysEnergyImmediatelyAndCanActivateTwiceWithoutTapping() {
        Permanent assemblyLine = addAssemblyLine();
        assemblyLine.tap();
        gd.playerEnergyCounters.put(player1.getId(), 6);
        int index = gd.playerBattlefields.get(player1.getId()).indexOf(assemblyLine);

        harness.activateAbility(player1, index, null, null);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());

        harness.activateAbility(player1, index, null, null);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken()).toList())
                .hasSize(2).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("The created Robot is an artifact creature whose combat damage gives energy")
    void createdRobotCanGenerateEnergyThroughCombat() {
        Permanent assemblyLine = addAssemblyLine();
        gd.playerEnergyCounters.put(player1.getId(), 3);
        int index = gd.playerBattlefields.get(player1.getId()).indexOf(assemblyLine);
        harness.activateAbility(player1, index, null, null);
        resolveAllTriggers();
        Permanent robot = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken()).findFirst().orElseThrow();
        robot.untap();
        robot.setSummoningSick(false);
        robot.setAttacking(true);

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    private Permanent addAttacker(com.github.laxika.magicalvibes.model.Card card) {
        Permanent permanent = addCreatureReady(player1, card);
        permanent.setAttacking(true);
        return permanent;
    }

    private Permanent addAssemblyLine() {
        return harness.addToBattlefieldAndReturn(player1, new AutomatedAssemblyLine());
    }

}
