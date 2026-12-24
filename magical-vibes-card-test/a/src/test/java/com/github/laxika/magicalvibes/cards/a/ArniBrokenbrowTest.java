package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArniBrokenbrow.class, GrizzlyBears.class})
class ArniBrokenbrowTest extends BaseCardTest {

    @Test
    @DisplayName("Boast sets base power to one when there are no other creatures")
    void boastWithNoOtherCreatures() {
        Permanent arni = addCreatureReady(player1, new ArniBrokenbrow());
        CombatHistoryFixtures.creatureAttacked(gd, arni);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, arni)).isEqualTo(3);
    }

    @Test
    @DisplayName("Boast ignores opposing creatures and does not track later power changes")
    void boastIgnoresOpponentsAndLocksInPower() {
        Permanent arni = addCreatureReady(player1, new ArniBrokenbrow());
        Permanent other = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponent = addCreatureReady(player2, new GrizzlyBears());
        PermanentGrants.setPowerBoost(gd, opponent, 8);
        CombatHistoryFixtures.creatureAttacked(gd, arni);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(3);

        PermanentGrants.setPowerBoost(gd, other, 5);
        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(3);
    }

    @Test
    @DisplayName("Boast sets Arni's base power to one plus the greatest other creature's actual power")
    void boastUsesGreatestActualPowerAtResolution() {
        Permanent arni = addCreatureReady(player1, new ArniBrokenbrow());
        GrizzlyBears otherCard = new GrizzlyBears();
        otherCard.setPower(3);
        otherCard.setToughness(5);
        Permanent other = addCreatureReady(player1, otherCard);
        CombatHistoryFixtures.creatureAttacked(gd, arni);
        PermanentGrants.setPowerBoost(gd, arni, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        PermanentGrants.setPowerBoost(gd, other, 2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, arni)).isEqualTo(3);
    }

    @Test
    @DisplayName("Boast can set Arni's base power below zero")
    void boastUsesNegativeGreatestPower() {
        Permanent arni = addCreatureReady(player1, new ArniBrokenbrow());
        GrizzlyBears otherCard = new GrizzlyBears();
        otherCard.setPower(-3);
        otherCard.setToughness(5);
        addCreatureReady(player1, otherCard);
        CombatHistoryFixtures.creatureAttacked(gd, arni);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(-2);
    }

    @Test
    @DisplayName("Declining Arni's boast leaves its power unchanged")
    void boastIsOptional() {
        Permanent arni = addCreatureReady(player1, new ArniBrokenbrow());
        CombatHistoryFixtures.creatureAttacked(gd, arni);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(3);
    }

    @Test
    @DisplayName("Boast can be activated only after attacking and only once each turn")
    void boastHasAttackAndOncePerTurnRestrictions() {
        Permanent arni = addCreatureReady(player1, new ArniBrokenbrow());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("attacked this turn");

        CombatHistoryFixtures.creatureAttacked(gd, arni);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once each turn");
    }

    @Test
    @DisplayName("Boasting after being declared as an attacker raises the combat damage Arni deals")
    void boastDuringCombatChangesCombatDamage() {
        Permanent arni = addCreatureReady(player1, new ArniBrokenbrow());
        Permanent other = addCreatureReady(player1, new GrizzlyBears());
        PermanentGrants.setPowerBoost(gd, other, 2);
        harness.setLife(player2, 20);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.activateAbility(player1, 0, null, null);
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, true);
        });
        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(5);

        resolveCombat();

        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("Boast can't be activated if Arni entered attacking without being declared as an attacker")
    void boastRequiresBeingDeclaredAsAttacker() {
        Permanent arni = addCreatureReady(player1, new ArniBrokenbrow());
        arni.enterAttacking(true);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("attacked this turn");
    }

    @Test
    @DisplayName("A +1/+1 counter on Arni applies on top of the base power set by boast")
    void countersApplyAfterBasePowerIsSet() {
        Permanent arni = addCreatureReady(player1, new ArniBrokenbrow());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent strongest = addCreatureReady(player1, new GrizzlyBears());
        strongest.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        arni.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        CombatHistoryFixtures.creatureAttacked(gd, arni);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, arni)).isEqualTo(4);
    }

    @Test
    @DisplayName("Boast's base-power change wears off at end of turn")
    void boastWearsOffAtEndOfTurn() {
        Permanent arni = addCreatureReady(player1, new ArniBrokenbrow());
        Permanent other = addCreatureReady(player1, new GrizzlyBears());
        PermanentGrants.setPowerBoost(gd, other, 2);
        CombatHistoryFixtures.creatureAttacked(gd, arni);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(5);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(3);
    }
}
