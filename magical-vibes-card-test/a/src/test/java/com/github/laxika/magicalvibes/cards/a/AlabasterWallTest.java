package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CinderElemental;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlabasterWall.class, CinderElemental.class, JaceBeleren.class, Plains.class})
class AlabasterWallTest extends BaseCardTest {

    @Test
    @DisplayName("The ability taps Alabaster Wall and prevents damage to a target creature")
    void preventsDamageToTargetCreature() {
        Permanent wall = addReadyWall(player1);
        Permanent target = addCreatureReady(player2, new CinderElemental());

        harness.activateAbility(player1, 0, null, target.getId());
        assertThat(wall.isTapped()).isTrue();

        harness.passBothPriorities();

        assertThat(Prevention.next(gd, target.getId())).isEqualTo(1);
        assertThat(Prevention.nextShieldsLeft(gd)).hasSize(1);
    }

    @Test
    @DisplayName("The ability can prevent damage to a target player")
    void preventsDamageToTargetPlayer() {
        addReadyWall(player1);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(Prevention.nextToPlayers(gd).get(player2.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The shield prevents the next damage dealt to the target creature")
    void preventsNextDamageToTargetCreature() {
        Permanent wall = addReadyWall(player1);
        addCreatureReady(player2, new CinderElemental());

        activateWallAbility(wall, wall.getId());

        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.activateAbility(player2, 0, 2, wall.getId());
        harness.passBothPriorities();

        assertThat(wall.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("The shield prevents the next damage dealt to the target player")
    void preventsNextDamageToTargetPlayer() {
        addReadyWall(player1);
        addCreatureReady(player2, new CinderElemental());
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.activateAbility(player2, 0, 2, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    @DisplayName("The shield prevents only one damage and is then consumed")
    void preventsOnlyTheNextDamage() {
        Permanent wall = addReadyWall(player1);
        addCreatureReady(player2, new CinderElemental());
        addCreatureReady(player2, new CinderElemental());

        activateWallAbility(wall, wall.getId());

        harness.addMana(player2, ManaColor.RED, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 4);
        harness.activateAbility(player2, 0, 2, wall.getId());
        harness.activateAbility(player2, 0, 2, wall.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(wall.getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @DisplayName("An unused shield expires at cleanup")
    void unusedShieldExpiresAtCleanup() {
        Permanent wall = addReadyWall(player1);

        activateWallAbility(wall, wall.getId());
        assertThat(Prevention.next(gd, wall.getId())).isEqualTo(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(Prevention.next(gd, wall.getId())).isZero();
    }

    @Test
    @DisplayName("The ability requires a target")
    void requiresTarget() {
        addReadyWall(player1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Two Walls can combine their shields on the same player")
    void combinesShieldsOnSamePlayer() {
        addReadyWall(player1);
        addReadyWall(player1);
        addCreatureReady(player2, new CinderElemental());

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 1, null, player1.getId());
        harness.passBothPriorities();

        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        harness.activateAbility(player2, 0, 3, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("Damage to another player does not consume the target's shield")
    void shieldOnlyProtectsChosenPlayer() {
        addReadyWall(player1);
        addCreatureReady(player2, new CinderElemental());
        addCreatureReady(player2, new CinderElemental());

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();

        harness.addMana(player2, ManaColor.RED, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 4);
        harness.activateAbility(player2, 0, 2, player2.getId());
        harness.passBothPriorities();
        harness.activateAbility(player2, 0, 2, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("A summoning-sick Wall cannot activate its tap ability")
    void summoningSicknessPreventsActivation() {
        Permanent wall = addReadyWall(player1);
        wall.setSummoningSick(true);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(wall.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A tapped Wall cannot activate its tap ability again")
    void tappedWallCannotActivateAgain() {
        addReadyWall(player1);
        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({AlabasterWall.class, CinderElemental.class, JaceBeleren.class})
    @DisplayName("The shield prevents damage dealt to a target planeswalker")
    void preventsDamageToTargetPlaneswalker() {
        addReadyWall(player1);
        addCreatureReady(player2, new CinderElemental());
        Permanent jace = harness.addToBattlefieldAndReturn(player1, new JaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, 3);

        harness.activateAbility(player1, 0, null, jace.getId());
        harness.passBothPriorities();

        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.activateAbility(player2, 0, 2, jace.getId());
        harness.passBothPriorities();

        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @CardUsed({AlabasterWall.class, Plains.class})
    @DisplayName("The ability cannot target a land")
    void cannotTargetLand() {
        Permanent wall = addReadyWall(player1);
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Plains());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, land.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(wall.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The ability still creates its shield after the Wall dies in response")
    void resolvesAfterWallDiesInResponse() {
        Permanent wall = addReadyWall(player1);
        addCreatureReady(player2, new CinderElemental());
        addCreatureReady(player2, new CinderElemental());

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 4);
        harness.activateAbility(player2, 0, 4, wall.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Alabaster Wall");
        harness.passBothPriorities();

        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.activateAbility(player2, 0, 2, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("The shield prevents 1 combat damage dealt to the target player")
    void preventsCombatDamageToTargetPlayer() {
        addReadyWall(player1);
        addCreatureReady(player2, new CinderElemental());

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();

        declareAttackers(player2, List.of(0));
        resolveCombat(player2);

        harness.assertLife(player1, 19);
    }

    private Permanent addReadyWall(Player player) {
        return addCreatureReady(player, new AlabasterWall());
    }

    private void activateWallAbility(Permanent wall, UUID targetId) {
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(wall), null, targetId);
        harness.passBothPriorities();
    }
}
