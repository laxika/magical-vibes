package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LoxodonStalwart;
import com.github.laxika.magicalvibes.cards.m.MagmaJet;
import com.github.laxika.magicalvibes.cards.o.OupheVandals;
import com.github.laxika.magicalvibes.cards.s.SparkElemental;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbunasChant.class, AjanisSunstriker.class, OupheVandals.class, MagmaJet.class, LoxodonStalwart.class, SparkElemental.class})
class AbunasChantTest extends BaseCardTest {

    @Test
    @DisplayName("Life-gain mode gives the controller 5 life")
    void lifeGainMode() {
        harness.setLife(player1, 10);
        cast(new int[]{0}, List.of(), false);

        assertThat(gd.getLife(player1.getId())).isEqualTo(15);
    }

    @Test
    @DisplayName("Prevention mode shields the target creature from the next 5 damage")
    void preventionMode() {
        Permanent creature = addCreatureReady(player2, new OupheVandals());
        cast(new int[]{1}, List.of(creature.getId()), false);

        assertThat(gd.permanentDamagePreventionShield(creature.getId())).isEqualTo(5);
    }

    @Test
    @DisplayName("Prevention mode expires at the end of the turn")
    void preventionModeExpiresAtEndOfTurn() {
        Permanent creature = addCreatureReady(player2, new OupheVandals());
        cast(new int[]{1}, List.of(creature.getId()), false);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.permanentDamagePreventionShield(creature.getId())).isZero();
    }

    @Test
    @DisplayName("Entwine pays {2} and resolves both modes")
    void entwineResolvesBothModes() {
        Permanent creature = addCreatureReady(player2, new OupheVandals());
        harness.setLife(player1, 10);
        cast(new int[]{0, 1}, List.of(creature.getId()), true);

        assertThat(gd.getLife(player1.getId())).isEqualTo(15);
        assertThat(gd.permanentDamagePreventionShield(creature.getId())).isEqualTo(5);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("Entwine without the additional mana is rejected")
    void entwineRequiresAdditionalMana() {
        Permanent creature = addCreatureReady(player2, new OupheVandals());
        harness.setHand(player1, List.of(new AbunasChant()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0, 1}, List.of(creature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Prevention mode rejects a player target")
    void preventionModeRequiresCreatureTarget() {
        harness.setHand(player1, List.of(new AbunasChant()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{1}, List.of(player2.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("This spell cannot target players");
    }

    @Test
    @DisplayName("The shield prevents only five damage across multiple damage events")
    void shieldIsConsumedAcrossDamageEvents() {
        Permanent creature = addCreatureReady(player2, new OupheVandals());
        cast(new int[]{1}, List.of(creature.getId()), false);
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new MagmaJet(), new MagmaJet(), new MagmaJet()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveInstant(player1, 0, creature.getId());
        assertThat(gd.permanentDamagePreventionShield(creature.getId())).isEqualTo(3);
        assertThat(creature.getMarkedDamage()).isZero();

        harness.castAndResolveInstant(player1, 0, creature.getId());
        assertThat(gd.permanentDamagePreventionShield(creature.getId())).isEqualTo(1);
        assertThat(creature.getMarkedDamage()).isZero();

        harness.castAndResolveInstant(player1, 0, creature.getId());
        assertThat(gd.permanentDamagePreventionShield(creature.getId())).isZero();
        assertThat(creature.getMarkedDamage()).isEqualTo(1);
        harness.assertOnBattlefield(player2, "Ouphe Vandals");
    }

    @Test
    @DisplayName("An entwined spell does not gain life if its only target becomes illegal")
    void entwinedSpellDoesNotResolveWithIllegalTarget() {
        Permanent creature = addCreatureReady(player2, new OupheVandals());
        harness.setLife(player1, 10);
        harness.setHand(player1, List.of(new AbunasChant()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.castModalInstantWithModes(player1, 0, 1, 2,
                new int[]{0, 1}, List.of(creature.getId()));

        harness.setHand(player2, List.of(new MagmaJet()));
        harness.setLibrary(player2, List.of());
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, creature.getId());
        harness.assertInGraveyard(player2, "Ouphe Vandals");
        harness.passBothPriorities();

        harness.assertLife(player1, 10);
        harness.assertInGraveyard(player1, "Abuna's Chant");
    }

    @Test
    @DisplayName("The shield prevents combat damage and keeps what it did not use")
    void shieldPreventsCombatDamage() {
        Permanent attacker = addCreatureReady(player1, new OupheVandals());
        Permanent blocker = addCreatureReady(player2, new LoxodonStalwart());
        cast(new int[]{1}, List.of(attacker.getId()), false);
        attacker.setAttacking(true);
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.resolveCombatDamage();

        assertThat(attacker.getMarkedDamage()).isZero();
        assertThat(gd.permanentDamagePreventionShield(attacker.getId())).isEqualTo(2);
        assertThat(blocker.getMarkedDamage()).isEqualTo(2);
        harness.assertOnBattlefield(player1, "Ouphe Vandals");
    }

    @Test
    @DisplayName("The shielded creature's controller chooses which of two blockers' simultaneous damage is prevented")
    void controllerChoosesWhichSimultaneousDamageIsPrevented() {
        Permanent attacker = addCreatureReady(player1, new LoxodonStalwart());
        Permanent firstBlocker = addCreatureReady(player2, new LoxodonStalwart());
        Permanent secondBlocker = addCreatureReady(player2, new SparkElemental());
        cast(new int[]{1}, List.of(attacker.getId()), false);
        attacker.setAttacking(true);
        firstBlocker.setBlocking(true);
        firstBlocker.addBlockingTarget(0);
        secondBlocker.setBlocking(true);
        secondBlocker.addBlockingTarget(0);

        resolveCombat();
        harness.handleCombatDamageAssigned(player1, 0,
                Map.of(firstBlocker.getId(), 2, secondBlocker.getId(), 1));

        // The blockers deal 6 damage at once and the shield prevents 5 of it, so player1 has to choose (CR 615.7).
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(attacker.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Only the damage its controller leaves unprevented is dealt, by the source that would deal it")
    void onlyTheUnpreventedSourceDealsDamage() {
        Permanent attacker = addCreatureReady(player1, new LoxodonStalwart());
        AjanisSunstriker lifelinker = new AjanisSunstriker();
        lifelinker.setPower(3);
        Permanent firstBlocker = addCreatureReady(player2, lifelinker);
        Permanent secondBlocker = addCreatureReady(player2, new SparkElemental());
        harness.setLife(player2, 20);
        cast(new int[]{1}, List.of(attacker.getId()), false);
        attacker.setAttacking(true);
        firstBlocker.setBlocking(true);
        firstBlocker.addBlockingTarget(0);
        secondBlocker.setBlocking(true);
        secondBlocker.addBlockingTarget(0);

        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> {
            resolveCombat();
            harness.handleCombatDamageAssigned(player1, 0,
                    Map.of(firstBlocker.getId(), 2, secondBlocker.getId(), 1));
            PendingInteraction.ColorChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(choice.playerId()).isEqualTo(player1.getId());
            assertThat(choice.options()).containsExactly(
                    "Prevent 3 damage from Ajani's Sunstriker and 2 from Spark Elemental",
                    "Prevent 2 damage from Ajani's Sunstriker and 3 from Spark Elemental");
            harness.handleListChoice(player1, choice.options().getLast());

            // Nobody passed priority: the damage is dealt before the active player gets it (CR 510.2, 510.3).
            assertThat(gd.pendingCombatDamageState).isNull();
            assertThat(attacker.getMarkedDamage()).isEqualTo(1);
            harness.assertLife(player2, 21);
        });

        assertThat(attacker.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.permanentDamagePreventionShield(attacker.getId())).isZero();
        harness.assertLife(player2, 21);
    }

    @Test
    @DisplayName("A shield that covers everything both blockers deal asks nothing")
    void coveringShieldAsksNothing() {
        Permanent attacker = addCreatureReady(player1, new LoxodonStalwart());
        Permanent firstBlocker = addCreatureReady(player2, new LoxodonStalwart());
        SparkElemental weaker = new SparkElemental();
        weaker.setPower(2);
        Permanent secondBlocker = addCreatureReady(player2, weaker);
        cast(new int[]{1}, List.of(attacker.getId()), false);
        attacker.setAttacking(true);
        firstBlocker.setBlocking(true);
        firstBlocker.addBlockingTarget(0);
        secondBlocker.setBlocking(true);
        secondBlocker.addBlockingTarget(0);

        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> {
            resolveCombat();
            harness.handleCombatDamageAssigned(player1, 0,
                    Map.of(firstBlocker.getId(), 2, secondBlocker.getId(), 1));
        });

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(attacker.getMarkedDamage()).isZero();
    }

    private void cast(int[] modes, List<java.util.UUID> targetIds, boolean entwined) {
        harness.setHand(player1, List.of(new AbunasChant()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        if (entwined) {
            harness.addMana(player1, ManaColor.COLORLESS, 2);
        }
        harness.castModalInstantWithModes(player1, 0, 1, 2, modes, targetIds);
        harness.passBothPriorities();
    }
}
