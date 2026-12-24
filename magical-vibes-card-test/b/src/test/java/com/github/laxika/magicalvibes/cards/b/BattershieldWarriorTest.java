package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BattershieldWarrior.class, GrizzlyBears.class})
class BattershieldWarriorTest extends BaseCardTest {

    @Test
    @DisplayName("Boast gives your creatures +1/+1 until end of turn")
    void boastBoostsCreaturesYouControl() {
        Permanent warrior = addCreatureReady(player1, new BattershieldWarrior());
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        CombatHistoryFixtures.creatureAttacked(gd, warrior);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, warrior)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, warrior)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, ownCreature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, ownCreature)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, opponentCreature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opponentCreature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Boast requires Battershield Warrior to have attacked this turn")
    void boastRequiresThisCreatureToHaveAttacked() {
        addCreatureReady(player1, new BattershieldWarrior());
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("attacked this turn");
    }

    @Test
    @DisplayName("Boast can be activated only once each turn")
    void boastOnlyOncePerTurn() {
        Permanent warrior = addCreatureReady(player1, new BattershieldWarrior());
        CombatHistoryFixtures.creatureAttacked(gd, warrior);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once each turn");
    }

    @Test
    @DisplayName("Boast boost expires at the end of the turn")
    void boostExpiresAtEndOfTurn() {
        Permanent warrior = addCreatureReady(player1, new BattershieldWarrior());
        CombatHistoryFixtures.creatureAttacked(gd, warrior);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, warrior)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, warrior)).isEqualTo(3);

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gqs.getEffectivePower(gd, warrior)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, warrior)).isEqualTo(2);
    }

    @Test
    @DisplayName("Boast affects creatures present at resolution, not creatures entering afterward")
    void boostUsesCreaturesPresentAtResolution() {
        Permanent warrior = addCreatureReady(player1, new BattershieldWarrior());
        CombatHistoryFixtures.creatureAttacked(gd, warrior);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, null, null);
        Permanent beforeResolution = addCreatureReady(player1, new BattershieldWarrior());
        harness.passBothPriorities();
        Permanent afterResolution = addCreatureReady(player1, new BattershieldWarrior());

        assertThat(gqs.getEffectivePower(gd, beforeResolution)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, beforeResolution)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, afterResolution)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, afterResolution)).isEqualTo(2);
    }

    @Test
    @DisplayName("Boast resolves even if its source leaves the battlefield")
    void boastResolvesWithoutSource() {
        Permanent warrior = addCreatureReady(player1, new BattershieldWarrior());
        Permanent remainingCreature = addCreatureReady(player1, new BattershieldWarrior());
        CombatHistoryFixtures.creatureAttacked(gd, warrior);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, null, null);
        gd.playerBattlefields.get(player1.getId()).remove(warrior);
        gd.playerGraveyards.get(player1.getId()).add(warrior.getCard());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, remainingCreature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, remainingCreature)).isEqualTo(3);
    }

    @Test
    @DisplayName("Boast can be activated before blockers once Battershield Warrior is declared as an attacker")
    void boastAfterBeingDeclaredAsAttacker() {
        Permanent warrior = addCreatureReady(player1, new BattershieldWarrior());
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        assertThat(gd.currentStep).isEqualTo(TurnStep.DECLARE_ATTACKERS);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, warrior)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, warrior)).isEqualTo(3);
    }

    @Test
    @DisplayName("Another creature attacking doesn't let Battershield Warrior boast")
    void anotherCreatureAttackingDoesNotEnableBoast() {
        addCreatureReady(player1, new BattershieldWarrior());
        addCreatureReady(player1, new GrizzlyBears());
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(1)));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("attacked this turn");
    }

    @Test
    @DisplayName("A Battershield Warrior put onto the battlefield attacking can't boast")
    void enteringAttackingDoesNotEnableBoast() {
        Permanent warrior = addCreatureReady(player1, new BattershieldWarrior());
        warrior.enterAttacking(true);
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("attacked this turn");
    }

    @Test
    @DisplayName("A player who gains control of an attacked Battershield Warrior can boast once for their own creatures")
    void newControllerCanBoastOnceAfterItAttacked() {
        Permanent warrior = addCreatureReady(player2, new BattershieldWarrior());
        Permanent formerControllersCreature = addCreatureReady(player2, new GrizzlyBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        CombatHistoryFixtures.creatureAttacked(gd, warrior);
        gd.playerBattlefields.get(player2.getId()).remove(warrior);
        gd.playerBattlefields.get(player1.getId()).add(warrior);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, warrior)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, warrior)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, formerControllersCreature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, formerControllersCreature)).isEqualTo(2);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once each turn");
    }
}
