package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.d.DuskLegionDreadnought;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MagitekArmor;
import com.github.laxika.magicalvibes.cards.s.SwiftReconfiguration;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BalthierAndFran.class, DuskLegionDreadnought.class, GrizzlyBears.class, MagitekArmor.class,
        SwiftReconfiguration.class})
class BalthierAndFranTest extends BaseCardTest {

    @Test
    @DisplayName("Balthier and Fran boosts itself while it is a Vehicle")
    void boostsItselfWhileItIsAVehicle() {
        Permanent balthier = addCreatureReady(player1, new BalthierAndFran());
        harness.setHand(player1, List.of(new SwiftReconfiguration()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castEnchantment(player1, 0, balthier.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, balthier)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, balthier)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, balthier, Keyword.REACH)).isTrue();
        assertThat(gqs.hasKeyword(gd, balthier, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("The crewed Vehicle attacking does not trigger once Balthier and Fran has left the battlefield")
    void doesNotTriggerAfterLeavingTheBattlefield() {
        Permanent vehicle = crewVehicle();
        gd.playerBattlefields.get(player1.getId())
                .removeIf(permanent -> permanent.getCard() instanceof BalthierAndFran);

        declareAttackers(player1, List.of(indexOf(player1, vehicle)), 1);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Balthier and Fran"));
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(PhaseFixtures.addedCombatPhases(gd)).isZero();
    }

    @Test
    @DisplayName("Balthier and Fran boosts Vehicles and grants them reach and vigilance")
    void boostsVehicles() {
        addCreatureReady(player1, new BalthierAndFran());
        Permanent vehicle = addCreatureReady(player1, new DuskLegionDreadnought());

        assertThat(gqs.getEffectivePower(gd, vehicle)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, vehicle)).isEqualTo(7);
        assertThat(gqs.hasKeyword(gd, vehicle, Keyword.REACH)).isTrue();
        assertThat(gqs.hasKeyword(gd, vehicle, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("A Vehicle crewed by Balthier and Fran can pay for an additional combat phase")
    void crewedVehicleCanPayForAdditionalCombat() {
        Permanent vehicle = crewVehicle();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        declareAttackers(player1, List.of(indexOf(player1, vehicle)), 1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.currentStep).isEqualTo(TurnStep.DECLARE_ATTACKERS);
        assertThat(gd.combatPhasesThisTurn()).isEqualTo(2);
    }

    @Test
    @DisplayName("The Vehicle attack trigger does not fire in a later combat phase")
    void doesNotTriggerInLaterCombat() {
        Permanent vehicle = crewVehicle();

        declareAttackers(player1, List.of(indexOf(player1, vehicle)), 2);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Balthier and Fran"));
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(PhaseFixtures.addedCombatPhases(gd)).isZero();
    }

    @Test
    @DisplayName("The trigger only watches the Vehicle that was crewed")
    void doesNotTriggerForAnotherAttacker() {
        Permanent vehicle = crewVehicle();
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(indexOf(player1, bear)), 1);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Balthier and Fran"));
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(PhaseFixtures.addedCombatPhases(gd)).isZero();
        assertThat(vehicle.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Crewing does not put a Balthier and Fran ability on the stack")
    void crewingDoesNotTriggerAnAbility() {
        addCreatureReady(player1, new BalthierAndFran());
        Permanent vehicle = addCreatureReady(player1, new MagitekArmor());

        harness.activateAbility(player1, indexOf(player1, vehicle), null, null);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Balthier and Fran"));
    }

    @Test
    @DisplayName("The Vehicle bonuses exclude opposing Vehicles and non-Vehicles")
    void bonusesOnlyAffectOwnVehicles() {
        Permanent source = addCreatureReady(player1, new BalthierAndFran());
        Permanent ownVehicle = addCreatureReady(player1, new MagitekArmor());
        Permanent opposingVehicle = addCreatureReady(player2, new MagitekArmor());

        assertThat(gqs.getEffectivePower(gd, ownVehicle)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, ownVehicle)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, ownVehicle, Keyword.REACH)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownVehicle, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, opposingVehicle)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, opposingVehicle)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, opposingVehicle, Keyword.REACH)).isFalse();
        assertThat(gqs.hasKeyword(gd, opposingVehicle, Keyword.VIGILANCE)).isFalse();
        assertThat(gqs.getEffectivePower(gd, source)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, source)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, source, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Declining payment does not add a combat phase")
    void canDeclinePayment() {
        Permanent vehicle = crewVehicle();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        declareAttackers(player1, List.of(indexOf(player1, vehicle)), 1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(PhaseFixtures.addedCombatPhases(gd)).isZero();
        assertThat(gd.combatPhasesThisTurn()).isEqualTo(1);
    }

    private Permanent crewVehicle() {
        addCreatureReady(player1, new BalthierAndFran());
        Permanent vehicle = addCreatureReady(player1, new DuskLegionDreadnought());

        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> {
            harness.activateAbility(player1, indexOf(player1, vehicle), null, null);
            harness.passBothPriorities();
        });
        vehicle.untap();
        return vehicle;
    }

    private void declareAttackers(Player player, List<Integer> attackerIndices, int combatPhaseNumber) {
        PhaseFixtures.setCombatPhasesBegun(gd, combatPhaseNumber);
        declareAttackers(player, attackerIndices);
    }

    private int indexOf(Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }

    @Test
    @DisplayName("A Vehicle crewed by another creature does not trigger the ability")
    void vehicleCrewedByAnotherCreatureDoesNotTrigger() {
        Permanent balthier = addCreatureReady(player1, new BalthierAndFran());
        balthier.tap();
        addCreatureReady(player1, new GrizzlyBears());
        Permanent vehicle = addCreatureReady(player1, new DuskLegionDreadnought());
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> {
            harness.activateAbility(player1, indexOf(player1, vehicle), null, null);
            harness.passBothPriorities();
        });
        vehicle.untap();

        declareAttackers(player1, List.of(indexOf(player1, vehicle)), 1);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Balthier and Fran"));
        assertThat(gd.interaction.activeInteraction()).isNull();
    }
}
