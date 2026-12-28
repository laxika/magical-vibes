package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.h.HulkingOgre;
import com.github.laxika.magicalvibes.cards.s.SquirmingMass;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({PhyrexianMonitor.class, HulkingOgre.class, SquirmingMass.class})
class PhyrexianMonitorTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving the activated ability grants a regeneration shield")
    void regenerationAbilityGrantsShield() {
        Permanent monitor = addCreatureReady(player1, new PhyrexianMonitor());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(monitor.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Activating the ability consumes one black mana without tapping Phyrexian Monitor")
    void activationConsumesBlackManaWithoutTapping() {
        Permanent monitor = addCreatureReady(player1, new PhyrexianMonitor());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(monitor.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The ability requires black mana")
    void abilityRequiresBlackMana() {
        addCreatureReady(player1, new PhyrexianMonitor());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Multiple activations create multiple regeneration shields")
    void multipleActivationsStackShields() {
        Permanent monitor = addCreatureReady(player1, new PhyrexianMonitor());
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(monitor.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Regeneration shield saves Phyrexian Monitor from lethal combat damage")
    void regenerationSavesFromLethalCombat() {
        Permanent monitor = addCreatureReady(player1, new PhyrexianMonitor());
        WaitingEffects.addRegenerationShields(gd, monitor.getId(), 1);
        monitor.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new HulkingOgre());
        attacker.setAttacking(true);
        blockAttackerAt(monitor, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Phyrexian Monitor");
        assertThat(monitor.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(monitor.getId())).isZero();
    }

    @Test
    @DisplayName("Regeneration shield is not spent by nonlethal combat damage")
    void nonlethalCombatDamageDoesNotSpendShield() {
        Permanent monitor = addCreatureReady(player1, new PhyrexianMonitor());
        WaitingEffects.addRegenerationShields(gd, monitor.getId(), 1);
        monitor.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new SquirmingMass());
        attacker.setAttacking(true);
        blockAttackerAt(monitor, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Phyrexian Monitor");
        assertThat(gd.regenerationShieldCount(monitor.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Phyrexian Monitor dies without a regeneration shield")
    void diesWithoutRegenerationShield() {
        Permanent monitor = addCreatureReady(player1, new PhyrexianMonitor());
        monitor.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new HulkingOgre());
        attacker.setAttacking(true);
        blockAttackerAt(monitor, 0);

        resolveCombat(player2);

        harness.assertNotOnBattlefield(player1, "Phyrexian Monitor");
        harness.assertInGraveyard(player1, "Phyrexian Monitor");
    }

    @Test
    @DisplayName("A tapped, summoning-sick Monitor can activate its regeneration ability")
    void tappedSummoningSickMonitorCanRegenerate() {
        Permanent monitor = harness.addToBattlefieldAndReturn(player1, new PhyrexianMonitor());
        monitor.setSummoningSick(true);
        monitor.tap();
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.regenerationShieldCount(monitor.getId())).isZero();
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(monitor.getId())).isEqualTo(1);
        assertThat(monitor.isTapped()).isTrue();
    }

    @Test
    @DisplayName("An activated regeneration shield replaces lethal combat destruction")
    void activatedShieldSavesMonitorAndRemovesItFromCombat() {
        Permanent monitor = addCreatureReady(player1, new PhyrexianMonitor());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        monitor.setBlocking(true);
        Permanent attacker = addCreatureReady(player2, new HulkingOgre());
        attacker.setAttacking(true);
        blockAttackerAt(monitor, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Phyrexian Monitor");
        harness.assertNotInGraveyard(player1, "Phyrexian Monitor");
        assertThat(monitor.isTapped()).isTrue();
        assertThat(monitor.isBlocking()).isFalse();
        assertThat(monitor.getMarkedDamage()).isZero();
        assertThat(gd.regenerationShieldCount(monitor.getId())).isZero();
    }
}
