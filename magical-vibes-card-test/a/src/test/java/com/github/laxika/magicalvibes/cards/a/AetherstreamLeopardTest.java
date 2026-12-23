package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AetherstreamLeopard.class, Shock.class})
class AetherstreamLeopardTest extends BaseCardTest {

    @Test
    @DisplayName("Entering gives its controller one energy counter")
    void entersWithOneEnergyCounter() {
        harness.setHand(player1, List.of(new AetherstreamLeopard()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Entering adds to its controller's energy and leaves the opponent's energy alone")
    void enteringAddsEnergyOnlyToItsController() {
        gd.playerEnergyCounters.put(player1.getId(), 3);
        gd.playerEnergyCounters.put(player2.getId(), 4);
        harness.setHand(player1, List.of(new AetherstreamLeopard()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(4);
        assertThat(gd.playerEnergyCounters.get(player2.getId())).isEqualTo(4);
    }

    @Test
    @DisplayName("Paying one energy as it attacks gives it +2/+0")
    void mayPayEnergyOnAttackForBoost() {
        Permanent leopard = addCreatureReady(player1, new AetherstreamLeopard());
        gd.playerEnergyCounters.put(player1.getId(), 1);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gqs.getEffectivePower(gd, leopard)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, leopard)).isEqualTo(3);
    }

    @Test
    @DisplayName("Declining to pay keeps the energy and gives no boost")
    void decliningEnergyPaymentDoesNothing() {
        Permanent leopard = addCreatureReady(player1, new AetherstreamLeopard());
        gd.playerEnergyCounters.put(player1.getId(), 1);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, leopard)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, leopard)).isEqualTo(3);
    }

    @Test
    @DisplayName("A player without energy can't get the boost")
    void cannotGetBoostWithoutEnergy() {
        Permanent leopard = addCreatureReady(player1, new AetherstreamLeopard());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
        assertThat(gqs.getEffectivePower(gd, leopard)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, leopard)).isEqualTo(3);
    }

    @Test
    @DisplayName("With extra energy only one is paid, for a single +2/+0")
    void paysOnlyOneEnergyEvenWhenMoreIsAvailable() {
        Permanent leopard = addCreatureReady(player1, new AetherstreamLeopard());
        gd.playerEnergyCounters.put(player1.getId(), 3);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, leopard)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, leopard)).isEqualTo(3);
    }

    @Test
    @DisplayName("An opponent's energy can't pay for the boost")
    void opponentsEnergyCannotPayForAttackBoost() {
        Permanent leopard = addCreatureReady(player1, new AetherstreamLeopard());
        gd.playerEnergyCounters.put(player2.getId(), 1);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
        assertThat(gd.playerEnergyCounters.get(player2.getId())).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, leopard)).isEqualTo(2);
    }

    @Test
    @DisplayName("The boost ends at end of turn and the paid energy stays spent")
    void attackBoostExpiresAtEndOfTurn() {
        Permanent leopard = addCreatureReady(player1, new AetherstreamLeopard());
        gd.playerEnergyCounters.put(player1.getId(), 1);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gqs.getEffectivePower(gd, leopard)).isEqualTo(4);
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.getEffectivePower(gd, leopard)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, leopard)).isEqualTo(3);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
    }

    @Test
    @DisplayName("Only the attacking Aetherstream Leopard triggers and gets the boost")
    void boostsOnlyTheAttackingLeopard() {
        Permanent attacker = addCreatureReady(player1, new AetherstreamLeopard());
        Permanent other = addCreatureReady(player1, new AetherstreamLeopard());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        declareAttackers(List.of(0));
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(2);
    }

    @Test
    @DisplayName("The energy can still be paid after Aetherstream Leopard dies in response to its attack trigger")
    void energyCanBePaidAfterSourceDies() {
        Permanent leopard = addCreatureReady(player1, new AetherstreamLeopard());
        gd.playerEnergyCounters.put(player1.getId(), 1);
        harness.setHand(player1, List.of(new Shock(), new Shock()));

        declareAttackers(List.of(0));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0, leopard.getId());
        harness.castAndResolveInstant(player1, 0, leopard.getId());
        harness.assertInGraveyard(player1, "Aetherstream Leopard");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
    }
}
