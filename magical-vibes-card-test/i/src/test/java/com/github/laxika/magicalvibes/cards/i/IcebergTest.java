package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.CastRequest;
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

@CardUsed({Iceberg.class})
class IcebergTest extends BaseCardTest {

    @Test
    @DisplayName("Casting with X=3 enters with 3 ice counters")
    void entersWithXIceCounters() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Iceberg()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLUE, 2);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(3).build());
        harness.passBothPriorities();

        Permanent iceberg = findIceberg(player1);
        assertThat(iceberg.getCounterCount(CounterType.ICE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Casting with X=0 enters with 0 ice counters")
    void entersWithZeroIceCounters() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Iceberg()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).build());
        harness.passBothPriorities();

        Permanent iceberg = findIceberg(player1);
        assertThat(iceberg.getCounterCount(CounterType.ICE)).isEqualTo(0);
    }

    @Test
    @DisplayName("{3} puts an ice counter on this enchantment")
    void payThreeAddsIceCounter() {
        Permanent iceberg = addReadyIceberg(player1, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(iceberg.getCounterCount(CounterType.ICE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Removing an ice counter adds {C}")
    void removeCounterAddsColorlessMana() {
        Permanent iceberg = addReadyIceberg(player1, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        int before = gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(before + 1);
        assertThat(iceberg.getCounterCount(CounterType.ICE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The mana ability can be activated during an opponent's upkeep")
    void manaAbilityCanBeActivatedDuringOpponentsUpkeep() {
        Permanent iceberg = addReadyIceberg(player1, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(iceberg.getCounterCount(CounterType.ICE)).isZero();
    }

    @Test
    @DisplayName("Cannot remove an ice counter when none remain")
    void cannotActivateWithoutIceCounters() {
        addReadyIceberg(player1, 0);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Adding a counter uses the stack and pays three mana before resolution")
    void counterIsAddedOnlyOnResolution() {
        Permanent iceberg = addReadyIceberg(player1, 0);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(iceberg.getCounterCount(CounterType.ICE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.stack).hasSize(1);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.passBothPriorities();

        assertThat(iceberg.getCounterCount(CounterType.ICE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Tapped Iceberg can convert every ice counter into mana without using the stack")
    void tappedIcebergCanRemoveCountersRepeatedly() {
        Permanent iceberg = addReadyIceberg(player1, 3);
        iceberg.tap();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        for (int remaining = 2; remaining >= 0; remaining--) {
            harness.activateAbility(player1, 0, 1, null, null);
            assertThat(iceberg.getCounterCount(CounterType.ICE)).isEqualTo(remaining);
            assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS))
                    .isEqualTo(3 - remaining);
            assertThat(gd.stack).isEmpty();
        }

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(iceberg.getCounterCount(CounterType.ICE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(3);
        assertThat(iceberg.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The counter-adding ability works while tapped during an opponent's upkeep")
    void tappedIcebergCanAddCounterDuringOpponentsUpkeep() {
        Permanent iceberg = addReadyIceberg(player1, 0);
        iceberg.tap();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(iceberg.getCounterCount(CounterType.ICE)).isEqualTo(1);
        assertThat(iceberg.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Two mana cannot pay for adding an ice counter")
    void cannotAddCounterWithInsufficientMana() {
        Permanent iceberg = addReadyIceberg(player1, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(iceberg.getCounterCount(CounterType.ICE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
    }

    private Permanent addReadyIceberg(Player player, int iceCounters) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new Iceberg());
        perm.setCounterCount(CounterType.ICE, iceCounters);
        return perm;
    }

    private Permanent findIceberg(Player player) {
        return findPermanent(player, "Iceberg");
    }
}
