package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CephalidLooter;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.w.Werebear;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AboshanCephalidEmperor.class, AboshansDesire.class, AvenFlock.class, CephalidLooter.class,
        Forest.class, Werebear.class})
class AboshanCephalidEmperorTest extends BaseCardTest {

    @Test
    @DisplayName("Tapping an untapped Octopus taps target permanent")
    void tappingOctopusTapsTargetPermanent() {
        Permanent aboshan = addCreatureReady(player1, new AboshanCephalidEmperor());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Forest());

        harness.activateAbility(player1, battlefieldIndex(player1, aboshan), null, target.getId());
        assertThat(aboshan.isTapped()).isTrue();
        assertThat(target.isTapped()).isFalse();

        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The first ability requires an untapped Octopus")
    void firstAbilityRequiresUntappedOctopus() {
        Permanent aboshan = addCreatureReady(player1, new AboshanCephalidEmperor());
        addCreatureReady(player1, new Werebear());
        aboshan.tap();
        Permanent target = addCreatureReady(player2, new Werebear());

        assertThatThrownBy(() -> harness.activateAbility(
                player1, battlefieldIndex(player1, aboshan), null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The first ability can tap an Octopus with summoning sickness")
    void firstAbilityCanUseSummoningSickOctopus() {
        Permanent aboshan = harness.addToBattlefieldAndReturn(player1, new AboshanCephalidEmperor());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Forest());

        harness.activateAbility(player1, battlefieldIndex(player1, aboshan), null, target.getId());
        assertThat(aboshan.isTapped()).isTrue();
        harness.passBothPriorities();
        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The three-blue ability taps every creature without flying")
    void threeBlueAbilityTapsCreaturesWithoutFlying() {
        Permanent aboshan = addCreatureReady(player1, new AboshanCephalidEmperor());
        Permanent groundCreature = addCreatureReady(player1, new Werebear());
        Permanent opposingGroundCreature = addCreatureReady(player2, new Werebear());
        Permanent flyer = addCreatureReady(player2, new AvenFlock());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.activateAbility(player1, battlefieldIndex(player1, aboshan), 1, null, null);
        harness.passBothPriorities();

        assertThat(aboshan.isTapped()).isTrue();
        assertThat(groundCreature.isTapped()).isTrue();
        assertThat(opposingGroundCreature.isTapped()).isTrue();
        assertThat(flyer.isTapped()).isFalse();
        assertThat(land.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The second ability requires three blue mana")
    void threeBlueAbilityRequiresThreeBlueMana() {
        Permanent aboshan = addCreatureReady(player1, new AboshanCephalidEmperor());
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.activateAbility(
                player1, battlefieldIndex(player1, aboshan), 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(aboshan.isTapped()).isFalse();
    }

    @Test
    @DisplayName("An opposing Octopus cannot pay the first ability's cost")
    void opposingOctopusCannotPayCost() {
        Permanent aboshan = addCreatureReady(player1, new AboshanCephalidEmperor());
        Permanent opposingAboshan = addCreatureReady(player2, new AboshanCephalidEmperor());
        aboshan.tap();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Forest());

        assertThatThrownBy(() -> harness.activateAbility(
                player1, battlefieldIndex(player1, aboshan), null, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(opposingAboshan.isTapped()).isFalse();
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The first ability can target an already tapped permanent you control")
    void firstAbilityCanTargetTappedOwnPermanent() {
        Permanent aboshan = harness.addToBattlefieldAndReturn(player1, new AboshanCephalidEmperor());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Forest());
        target.tap();

        harness.activateAbility(player1, battlefieldIndex(player1, aboshan), null, target.getId());
        assertThat(aboshan.isTapped()).isTrue();
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The three-blue ability works while Aboshan is tapped and summoning sick")
    void threeBlueAbilityWorksWhileTappedAndSummoningSick() {
        Permanent aboshan = harness.addToBattlefieldAndReturn(player1, new AboshanCephalidEmperor());
        aboshan.tap();
        Permanent target = addCreatureReady(player2, new Werebear());
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.activateAbility(player1, battlefieldIndex(player1, aboshan), 1, null, null);
        assertThat(target.isTapped()).isFalse();
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Another summoning-sick Octopus can be chosen to pay the first ability's cost")
    @CardUsed({AboshanCephalidEmperor.class, CephalidLooter.class, Forest.class})
    void anotherOctopusCanPayCost() {
        Permanent aboshan = addCreatureReady(player1, new AboshanCephalidEmperor());
        Permanent looter = harness.addToBattlefieldAndReturn(player1, new CephalidLooter());
        looter.setSummoningSick(true);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Forest());

        harness.activateAbility(player1, battlefieldIndex(player1, aboshan), null, target.getId());
        harness.handlePermanentChosen(player1, looter.getId());
        assertThat(looter.isTapped()).isTrue();
        assertThat(aboshan.isTapped()).isFalse();
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
        assertThat(aboshan.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The three-blue ability checks flying on resolution, including flying granted by an Aura")
    @CardUsed({AboshanCephalidEmperor.class, AboshansDesire.class, Werebear.class})
    void threeBlueAbilityChecksGrantedFlyingOnResolution() {
        Permanent aboshan = addCreatureReady(player1, new AboshanCephalidEmperor());
        Permanent enchanted = addCreatureReady(player2, new Werebear());
        Permanent grounded = addCreatureReady(player2, new Werebear());
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.activateAbility(player1, battlefieldIndex(player1, aboshan), 1, null, null);
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new AboshansDesire());
        aura.setAttachedTo(enchanted.getId());
        harness.passBothPriorities();

        assertThat(enchanted.isTapped()).isFalse();
        assertThat(grounded.isTapped()).isTrue();
    }

    private int battlefieldIndex(Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }
}
