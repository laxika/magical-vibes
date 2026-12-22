package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.m.Manabarbs;
import com.github.laxika.magicalvibes.cards.p.PlanarNexus;
import com.github.laxika.magicalvibes.cards.s.SimicGuildgate;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BaldursGate.class, SimicGuildgate.class, PlanarNexus.class, Manabarbs.class})
class BaldursGateTest extends BaseCardTest {

    @Test
    @DisplayName("The first ability adds one colorless mana")
    void firstAbilityAddsColorlessMana() {
        Permanent gate = harness.addToBattlefieldAndReturn(player1, new BaldursGate());

        harness.activateAbility(player1, indexOf(gate), 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("The second ability adds one mana for each other Gate you control")
    void secondAbilityAddsManaForOtherGatesYouControl() {
        Permanent gate = harness.addToBattlefieldAndReturn(player1, new BaldursGate());
        harness.addToBattlefield(player1, new SimicGuildgate());
        harness.addToBattlefield(player1, new SimicGuildgate());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, indexOf(gate), 1, null, null);
        harness.handleListChoice(player1, ManaColor.RED.name());

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(2);
    }

    @Test
    @DisplayName("The second ability doesn't count Baldur's Gate itself or Gates an opponent controls")
    void secondAbilityExcludesThisGateAndOpponentsGates() {
        Permanent gate = harness.addToBattlefieldAndReturn(player1, new BaldursGate());
        harness.addToBattlefield(player1, new SimicGuildgate());
        harness.addToBattlefield(player2, new SimicGuildgate());
        harness.addToBattlefield(player2, new SimicGuildgate());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, indexOf(gate), 1, null, null);
        harness.handleListChoice(player1, ManaColor.BLUE.name());

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("With no other Gates the second ability pays its costs and adds no mana")
    void secondAbilityWithNoOtherGatesPaysCostsAndAddsNoMana() {
        Permanent gate = harness.addToBattlefieldAndReturn(player1, new BaldursGate());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, indexOf(gate), 1, null, null);

        assertThat(gate.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = ManaColor.class, names = {"WHITE", "BLUE", "BLACK", "RED", "GREEN"})
    @DisplayName("All the mana of the second ability is of the one chosen color")
    void secondAbilityProducesEntireBatchInTheChosenColor(ManaColor color) {
        Permanent gate = harness.addToBattlefieldAndReturn(player1, new BaldursGate());
        harness.addToBattlefield(player1, new SimicGuildgate());
        harness.addToBattlefield(player1, new SimicGuildgate());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, indexOf(gate), 1, null, null);
        harness.handleListChoice(player1, color.name());

        assertThat(gate.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(color)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The second ability can't be activated with less than two mana available")
    void secondAbilityCannotUseItsOwnProceedsToPayItsCost() {
        Permanent gate = harness.addToBattlefieldAndReturn(player1, new BaldursGate());
        harness.addToBattlefield(player1, new SimicGuildgate());
        harness.addToBattlefield(player1, new SimicGuildgate());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, indexOf(gate), 1, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gate.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The first ability taps Baldur's Gate, doesn't use the stack and can't be activated again while tapped")
    void firstAbilityTapsTheGateAndResolvesWithoutTheStack() {
        Permanent gate = harness.addToBattlefieldAndReturn(player1, new BaldursGate());

        harness.activateAbility(player1, indexOf(gate), 0, null, null);

        assertThat(gate.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThatThrownBy(() -> harness.activateAbility(player1, indexOf(gate), 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("A land that is a Gate through its own ability counts, and so does a tapped Gate")
    void secondAbilityCountsGrantedGateTypeAndTappedGates() {
        Permanent gate = harness.addToBattlefieldAndReturn(player1, new BaldursGate());
        harness.addToBattlefield(player1, new PlanarNexus());
        harness.addToBattlefieldAndReturn(player1, new SimicGuildgate()).tap();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, indexOf(gate), 1, null, null);
        harness.handleListChoice(player1, ManaColor.GREEN.name());

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(2);
    }

    @Test
    @DisplayName("The second ability triggers Manabarbs once however much mana it adds")
    void secondAbilityAddingManaTriggersManabarbsOnce() {
        harness.addToBattlefield(player2, new Manabarbs());
        Permanent gate = harness.addToBattlefieldAndReturn(player1, new BaldursGate());
        harness.addToBattlefield(player1, new SimicGuildgate());
        harness.addToBattlefield(player1, new SimicGuildgate());
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, indexOf(gate), 1, null, null);
        harness.handleListChoice(player1, ManaColor.RED.name());
        resolveAllTriggers();

        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("The second ability adding no mana doesn't trigger Manabarbs (CR 106.12a)")
    void secondAbilityAddingNoManaDoesNotTriggerManabarbs() {
        harness.addToBattlefield(player2, new Manabarbs());
        Permanent gate = harness.addToBattlefieldAndReturn(player1, new BaldursGate());
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, indexOf(gate), 1, null, null);
        resolveAllTriggers();

        assertThat(gate.isTapped()).isTrue();
        harness.assertLife(player1, 20);
    }

    private int indexOf(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }
}
