package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.k.KavuTitan;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({MetathranZombie.class, KavuTitan.class})
class MetathranZombieTest extends BaseCardTest {

    @Test
    @DisplayName("Activating regeneration grants Metathran Zombie a regeneration shield")
    void activatingRegenerationGrantsShield() {
        Permanent zombie = addCreatureReady(player1, new MetathranZombie());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(zombie.getId())).isEqualTo(1);
        assertThat(zombie.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Regeneration cannot be activated with nonblack mana")
    void regenerationRequiresBlackMana() {
        Permanent zombie = addCreatureReady(player1, new MetathranZombie());
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        assertThat(gd.regenerationShieldCount(zombie.getId())).isZero();
    }

    @Test
    @DisplayName("A regeneration shield saves Metathran Zombie from lethal combat damage")
    void regenerationSavesFromLethalCombatDamage() {
        Permanent zombie = addCreatureReady(player1, new MetathranZombie());
        WaitingEffects.addRegenerationShields(gd, zombie.getId(), 1);
        zombie.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new KavuTitan());
        attacker.setAttacking(true);
        blockAttackerAt(zombie, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Metathran Zombie");
        assertThat(gd.regenerationShieldCount(findPermanent(player1, "Metathran Zombie").getId())).isZero();
    }

    @Test
    @DisplayName("Metathran Zombie dies from lethal combat damage without a regeneration shield")
    void diesWithoutRegenerationShield() {
        Permanent zombie = addCreatureReady(player1, new MetathranZombie());
        zombie.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new KavuTitan());
        attacker.setAttacking(true);
        blockAttackerAt(zombie, 0);

        resolveCombat(player2);

        harness.assertNotOnBattlefield(player1, "Metathran Zombie");
        harness.assertInGraveyard(player1, "Metathran Zombie");
    }

    @Test
    @DisplayName("Regeneration can be activated while tapped and summoning sick")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent zombie = harness.addToBattlefieldAndReturn(player1, new MetathranZombie());
        zombie.setSummoningSick(true);
        zombie.tap();
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(zombie.getId())).isEqualTo(1);
        assertThat(zombie.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Repeated activations create separate regeneration shields")
    void repeatedActivationsCreateSeparateShields() {
        Permanent zombie = addCreatureReady(player1, new MetathranZombie());
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(zombie.getId())).isEqualTo(2);
        assertThat(zombie.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Activated regeneration saves the blocker, taps it, and removes damage and combat status")
    void activatedRegenerationReplacesLethalCombatDestruction() {
        Permanent zombie = addCreatureReady(player1, new MetathranZombie());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        zombie.setBlocking(true);
        Permanent attacker = addCreatureReady(player2, new KavuTitan());
        attacker.setAttacking(true);
        blockAttackerAt(zombie, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Metathran Zombie");
        harness.assertNotInGraveyard(player1, "Metathran Zombie");
        assertThat(gd.regenerationShieldCount(zombie.getId())).isZero();
        assertThat(zombie.isTapped()).isTrue();
        assertThat(zombie.getMarkedDamage()).isZero();
        assertThat(zombie.isBlocking()).isFalse();
        assertThat(blockedPositions(zombie)).isEmpty();
        harness.assertLife(player1, 20);
    }
}
