package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.i.Incinerate;
import com.github.laxika.magicalvibes.cards.z.ZuranSpellcaster;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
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

@CardUsed({BalduvianHydra.class, BalduvianBears.class, Incinerate.class, ZuranSpellcaster.class})
class BalduvianHydraTest extends BaseCardTest {

    @Test
    @DisplayName("Casting with X=3 enters with three +1/+0 counters, making it a 3/1")
    void entersWithXCounters() {
        harness.setHand(player1, List.of(new BalduvianHydra()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        gs.playCard(gd, player1, 0, 3, null, null);
        harness.passBothPriorities();

        Permanent hydra = findPermanent(player1, "Balduvian Hydra");
        assertThat(hydra.getCounterCount(CounterType.PLUS_ONE_PLUS_ZERO)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, hydra)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, hydra)).isEqualTo(1);
    }

    @Test
    @DisplayName("Casting with X=0 enters with no counters and survives as a 0/1")
    void entersWithNoCountersAtXZero() {
        harness.setHand(player1, List.of(new BalduvianHydra()));
        harness.addMana(player1, ManaColor.RED, 2);

        gs.playCard(gd, player1, 0, 0, null, null);
        harness.passBothPriorities();

        Permanent hydra = findPermanent(player1, "Balduvian Hydra");
        assertThat(hydra.getCounterCount(CounterType.PLUS_ONE_PLUS_ZERO)).isEqualTo(0);
        assertThat(gqs.getEffectivePower(gd, hydra)).isEqualTo(0);
    }

    @Test
    @DisplayName("Removing a +1/+0 counter shields it from the next 1 damage")
    void removeCounterShieldsSelf() {
        Permanent hydra = addCreatureReady(player1, new BalduvianHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ZERO, 3);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(hydra.getCounterCount(CounterType.PLUS_ONE_PLUS_ZERO)).isEqualTo(2);
        assertThat(gd.permanentDamagePreventionShield(hydra.getId())).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, hydra)).isEqualTo(2);
    }

    @Test
    @DisplayName("The shield prevents the next 1 noncombat damage dealt to it")
    void shieldPreventsNoncombatDamage() {
        Permanent hydra = addCreatureReady(player1, new BalduvianHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ZERO, 3);
        addCreatureReady(player1, new ZuranSpellcaster());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.activateAbility(player1, 1, null, hydra.getId());
        harness.passBothPriorities();

        assertThat(hydra.getMarkedDamage()).isEqualTo(0);
        assertThat(gd.permanentDamagePreventionShield(hydra.getId())).isEqualTo(0);
    }

    @Test
    @DisplayName("The shield prevents the next 1 combat damage dealt to it")
    void shieldPreventsCombatDamage() {
        Permanent hydra = addCreatureReady(player1, new BalduvianHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ZERO, 3);
        Permanent attacker = addCreatureReady(player2, new BalduvianBears());
        attacker.setAttacking(true);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(hydra.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.permanentDamagePreventionShield(hydra.getId())).isEqualTo(0);
    }

    @Test
    @DisplayName("Cannot remove a +1/+0 counter when none remain")
    void cannotActivateWithoutCounters() {
        Permanent hydra = addCreatureReady(player1, new BalduvianHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ZERO, 0);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("{R}{R}{R} during your upkeep puts a +1/+0 counter on it")
    void upkeepAbilityAddsCounter() {
        Permanent hydra = addCreatureReady(player1, new BalduvianHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ZERO, 1);

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.RED, 3);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(hydra.getCounterCount(CounterType.PLUS_ONE_PLUS_ZERO)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, hydra)).isEqualTo(2);
    }

    @Test
    @DisplayName("The {R}{R}{R} ability cannot be activated outside your upkeep")
    void upkeepAbilityCannotBeActivatedInMainPhase() {
        addCreatureReady(player1, new BalduvianHydra());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("upkeep");
    }

    @Test
    @DisplayName("The {R}{R}{R} ability cannot be activated during an opponent's upkeep")
    void upkeepAbilityCannotBeActivatedDuringOpponentsUpkeep() {
        addCreatureReady(player1, new BalduvianHydra());

        advanceToUpkeep(player2);
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("upkeep");
    }

    @Test
    @DisplayName("The prevention shield applies only to damage dealt to that Hydra")
    void shieldAppliesOnlyToSourceHydra() {
        Permanent hydra = addCreatureReady(player1, new BalduvianHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ZERO, 1);
        Permanent bear = addCreatureReady(player1, new BalduvianBears());
        addCreatureReady(player1, new ZuranSpellcaster());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.activateAbility(player1, 2, null, bear.getId());
        harness.passBothPriorities();

        assertThat(gd.permanentDamagePreventionShield(hydra.getId())).isEqualTo(1);
        assertThat(bear.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("The prevention shield clears at end of turn")
    void shieldClearedAtEndOfTurn() {
        Permanent hydra = addCreatureReady(player1, new BalduvianHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ZERO, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        assertThat(gd.permanentDamagePreventionShield(hydra.getId())).isEqualTo(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.permanentDamagePreventionShield(hydra.getId())).isEqualTo(0);
    }

    @Test
    @DisplayName("The counter is paid immediately, before the prevention ability resolves")
    void counterPaidBeforeShieldResolves() {
        Permanent hydra = addCreatureReady(player1, new BalduvianHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ZERO, 1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(hydra.getCounterCount(CounterType.PLUS_ONE_PLUS_ZERO)).isZero();
        assertThat(gd.permanentDamagePreventionShield(hydra.getId())).isZero();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.passBothPriorities();
        assertThat(gd.permanentDamagePreventionShield(hydra.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A +1/+1 counter cannot pay the +1/+0 counter removal cost")
    void cannotPayWithDifferentCounterType() {
        Permanent hydra = addCreatureReady(player1, new BalduvianHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(hydra.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.permanentDamagePreventionShield(hydra.getId())).isZero();
    }

    @Test
    @DisplayName("One counter removal doesn't save it from a 3-damage spell")
    void singleShieldDoesNotStopLargerDamage() {
        Permanent hydra = addCreatureReady(player1, new BalduvianHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ZERO, 3);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new Incinerate()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0, hydra.getId());

        harness.assertInGraveyard(player1, "Balduvian Hydra");
    }

    @Test
    @DisplayName("Damage dealt in response to the prevention ability is not prevented")
    void damageInResponseIsNotPrevented() {
        Permanent hydra = addCreatureReady(player1, new BalduvianHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ZERO, 3);
        addCreatureReady(player1, new ZuranSpellcaster());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.activateAbility(player1, 1, null, hydra.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Balduvian Hydra");

        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.permanentDamagePreventionShield(hydra.getId())).isZero();
    }

    @Test
    @DisplayName("The upkeep ability can be activated repeatedly in one upkeep, even with no counters on it")
    void upkeepAbilityCanBeActivatedRepeatedly() {
        Permanent hydra = addCreatureReady(player1, new BalduvianHydra());

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.RED, 6);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(hydra.getCounterCount(CounterType.PLUS_ONE_PLUS_ZERO)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, hydra)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, hydra)).isEqualTo(1);
    }

    @Test
    @DisplayName("Two counter removals prevent both damage from a 2/2 attacker")
    void multipleShieldsPreventLethalCombatDamage() {
        Permanent hydra = addCreatureReady(player1, new BalduvianHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ZERO, 4);
        Permanent attacker = addCreatureReady(player2, new BalduvianBears());
        attacker.setAttacking(true);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Balduvian Hydra");
        harness.assertInGraveyard(player2, "Balduvian Bears");
        assertThat(hydra.getCounterCount(CounterType.PLUS_ONE_PLUS_ZERO)).isEqualTo(2);
        assertThat(hydra.getMarkedDamage()).isZero();
        assertThat(gd.permanentDamagePreventionShield(hydra.getId())).isZero();
    }
}
