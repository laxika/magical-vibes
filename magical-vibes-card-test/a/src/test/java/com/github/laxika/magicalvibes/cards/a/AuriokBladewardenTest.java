package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.t.Terror;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AuriokBladewarden.class, AlphaMyr.class, AncientDen.class, Terror.class})
class AuriokBladewardenTest extends BaseCardTest {

    @Test
    @DisplayName("Tapping gives a target creature +X/+X equal to Auriok Bladewarden's current power")
    void tappingBoostsByCurrentPower() {
        Permanent bladewarden = addReadyBladewarden(player1);
        bladewarden.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());

        harness.activateAbility(player1, 0, null, target.getId());
        assertThat(bladewarden.isTapped()).isTrue();

        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(4);
    }

    @Test
    @DisplayName("The boost uses Auriok Bladewarden's power when the ability resolves")
    void usesPowerAtResolution() {
        Permanent bladewarden = addReadyBladewarden(player1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());

        harness.activateAbility(player1, 0, null, target.getId());
        bladewarden.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(4);
    }

    @Test
    @DisplayName("The boost expires at end of turn")
    void boostExpiresAtEndOfTurn() {
        addReadyBladewarden(player1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(1);
    }

    @Test
    @DisplayName("The ability can target an opponent's creature")
    void canTargetOpponentCreature() {
        addReadyBladewarden(player1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
    }

    @Test
    @DisplayName("The ability can target a creature you control")
    void canTargetOwnCreature() {
        addReadyBladewarden(player1);
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AlphaMyr());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
    }

    @Test
    @DisplayName("The boost uses Auriok Bladewarden's last known power if it leaves before resolution")
    void usesLastKnownPowerIfSourceLeaves() {
        Permanent bladewarden = addReadyBladewarden(player1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());

        harness.activateAbility(player1, 0, null, target.getId());
        gd.playerBattlefields.get(player1.getId()).remove(bladewarden);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
    }

    @Test
    @DisplayName("The ability cannot target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        addReadyBladewarden(player1);
        Permanent land = harness.addToBattlefieldAndReturn(player2, new AncientDen());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, land.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Auriok Bladewarden can boost itself without recalculating X after the boost")
    void canTargetItself() {
        Permanent bladewarden = addReadyBladewarden(player1);

        harness.activateAbility(player1, 0, null, bladewarden.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bladewarden)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bladewarden)).isEqualTo(2);
    }

    @Test
    @DisplayName("Zero source power gives no boost")
    void zeroPowerGivesNoBoost() {
        Permanent bladewarden = addReadyBladewarden(player1);
        PermanentGrants.setPowerBoost(gd, bladewarden, -1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(1);
    }

    @Test
    @DisplayName("Negative source power gives no boost instead of shrinking the target")
    void negativePowerGivesNoBoost() {
        Permanent bladewarden = addReadyBladewarden(player1);
        PermanentGrants.setPowerBoost(gd, bladewarden, -3);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bladewarden)).isEqualTo(-2);
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(1);
    }

    @Test
    @DisplayName("The boost doesn't change if Auriok Bladewarden's power changes after resolution")
    void boostIsLockedInAfterResolution() {
        Permanent bladewarden = addReadyBladewarden(player1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        bladewarden.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        assertThat(gqs.getEffectivePower(gd, bladewarden)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
    }

    @Test
    @DisplayName("A summoning-sick Bladewarden cannot pay the tap cost")
    void cannotActivateWhileSummoningSick() {
        harness.addToBattlefield(player1, new AuriokBladewarden());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A tapped Bladewarden cannot pay the tap cost again")
    void cannotActivateWhileTapped() {
        Permanent bladewarden = addReadyBladewarden(player1);
        bladewarden.tap();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The boost uses power immediately before destruction, including changes after activation")
    void usesLastKnownPowerWhenDestroyedInResponse() {
        Permanent bladewarden = addReadyBladewarden(player1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());

        harness.activateAbility(player1, 0, null, target.getId());
        bladewarden.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setHand(player2, List.of(new Terror()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, bladewarden.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bladewarden);
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(4);
    }

    private Permanent addReadyBladewarden(Player player) {
        return addCreatureReady(player, new AuriokBladewarden());
    }
}
