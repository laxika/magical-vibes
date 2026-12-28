package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DeepwoodGhoul.class, GrizzlyBears.class})
class DeepwoodGhoulTest extends BaseCardTest {

    @Test
    @DisplayName("Life is paid on activation, but the shield waits for resolution")
    void lifeIsPaidBeforeShieldResolves() {
        Permanent ghoul = addCreatureReady(player1, new DeepwoodGhoul());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);

        harness.assertLife(player1, 18);
        assertThat(gd.regenerationShieldCount(ghoul.getId())).isZero();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        assertThat(gd.regenerationShieldCount(ghoul.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A tapped Ghoul can activate repeatedly, paying for each shield")
    void tappedGhoulCanCreateMultipleShields() {
        Permanent ghoul = addCreatureReady(player1, new DeepwoodGhoul());
        ghoul.tap();
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertLife(player1, 16);
        assertThat(gd.regenerationShieldCount(ghoul.getId())).isEqualTo(2);
        assertThat(ghoul.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The activated shield replaces lethal combat damage destruction")
    void activatedShieldRemovesDamageAndRemovesGhoulFromCombat() {
        Permanent ghoul = addCreatureReady(player1, new DeepwoodGhoul());
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        ghoul.setBlocking(true);
        attacker.setAttacking(true);
        blockAttackerAt(ghoul, 0);

        resolveCombat(player2);

        harness.assertLife(player1, 18);
        harness.assertOnBattlefield(player1, "Deepwood Ghoul");
        harness.assertNotInGraveyard(player1, "Deepwood Ghoul");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(ghoul.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(ghoul.getId())).isZero();
        assertThat(ghoul.getMarkedDamage()).isZero();
        assertThat(ghoul.isBlocking()).isFalse();
        assertThat(blockedPositions(ghoul)).isEmpty();
    }

    @Test
    @DisplayName("Paying 2 life grants a regeneration shield")
    void payLifeGrantsRegenerationShield() {
        Permanent ghoul = addCreatureReady(player1, new DeepwoodGhoul());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(gd.regenerationShieldCount(ghoul.getId())).isEqualTo(1);
        assertThat(ghoul.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Cannot activate ability with less than 2 life")
    void cannotActivateWithInsufficientLife() {
        addCreatureReady(player1, new DeepwoodGhoul());
        harness.setLife(player1, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough life");
    }

    @Test
    @DisplayName("Can activate its non-tap ability with summoning sickness")
    void canActivateWithSummoningSickness() {
        Permanent ghoul = harness.addToBattlefieldAndReturn(player1, new DeepwoodGhoul());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(gd.regenerationShieldCount(ghoul.getId())).isEqualTo(1);
        assertThat(ghoul.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Regeneration shield saves Deepwood Ghoul from lethal combat damage")
    void regenerationSavesFromLethalCombatDamage() {
        // Deepwood Ghoul (2/1) with a regen shield blocks Grizzly Bears (2/2)
        Permanent ghoul = addCreatureReady(player1, new DeepwoodGhoul());
        WaitingEffects.addRegenerationShields(gd, ghoul.getId(), 1);
        ghoul.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);
        blockAttackerAt(ghoul, 0);

        resolveCombat(player2);

        // Ghoul survives via regeneration, tapped, shield consumed
        harness.assertOnBattlefield(player1, "Deepwood Ghoul");
        assertThat(ghoul.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(ghoul.getId())).isEqualTo(0);
    }

    @Test
    @DisplayName("Deepwood Ghoul dies in combat without a regeneration shield")
    void diesWithoutRegenerationShield() {
        Permanent ghoul = addCreatureReady(player1, new DeepwoodGhoul());
        ghoul.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);
        blockAttackerAt(ghoul, 0);

        resolveCombat(player2);

        harness.assertNotOnBattlefield(player1, "Deepwood Ghoul");
        harness.assertInGraveyard(player1, "Deepwood Ghoul");
    }
}
