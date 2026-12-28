package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.d.DrudgeBeetle;
import com.github.laxika.magicalvibes.cards.e.ExperimentOne;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GrimRoustabout.class, DrudgeBeetle.class})
class GrimRoustaboutTest extends BaseCardTest {

    @Test
    @DisplayName("Accepting unleash puts a +1/+1 counter on it as it enters")
    void unleashedEntersWithCounter() {
        castRoustabout(true);

        Permanent roustabout = findPermanent(player1, "Grim Roustabout");
        assertThat(roustabout.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, roustabout)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, roustabout)).isEqualTo(2);
    }

    @Test
    @DisplayName("Declining unleash leaves it without a counter")
    void decliningLeavesNoCounter() {
        castRoustabout(false);

        Permanent roustabout = findPermanent(player1, "Grim Roustabout");
        assertThat(roustabout.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("An unleashed Grim Roustabout can't block")
    void unleashedCantBlock() {
        Permanent roustabout = addCreatureReady(player1, new GrimRoustabout());
        roustabout.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        addCreatureReady(player2, new DrudgeBeetle());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        assertThatThrownBy(() -> gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Without a +1/+1 counter it blocks normally")
    void blocksWithoutCounter() {
        addCreatureReady(player1, new GrimRoustabout());
        addCreatureReady(player2, new DrudgeBeetle());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));

        assertThat(findPermanent(player1, "Grim Roustabout").isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Resolving the regeneration ability grants a regeneration shield")
    void regenerationGrantsShield() {
        addCreatureReady(player1, new GrimRoustabout());
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(findPermanent(player1, "Grim Roustabout").getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The regeneration shield saves it from lethal combat damage")
    void regenerationSavesFromLethalCombatDamage() {
        Permanent roustabout = addCreatureReady(player1, new GrimRoustabout());
        WaitingEffects.addRegenerationShields(gd, roustabout.getId(), 1);
        roustabout.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new DrudgeBeetle());
        attacker.setAttacking(true);
        blockAttackerAt(roustabout, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Grim Roustabout");
        Permanent survivor = findPermanent(player1, "Grim Roustabout");
        assertThat(survivor.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(survivor.getId())).isZero();
    }

    @Test
    @DisplayName("Without a shield it dies to lethal combat damage")
    void diesWithoutShield() {
        Permanent roustabout = addCreatureReady(player1, new GrimRoustabout());
        roustabout.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new DrudgeBeetle());
        attacker.setAttacking(true);
        blockAttackerAt(roustabout, 0);

        resolveCombat(player2);

        harness.assertInGraveyard(player1, "Grim Roustabout");
    }

    @Test
    @DisplayName("Cannot activate regeneration without enough mana")
    void cannotActivateWithoutMana() {
        addCreatureReady(player1, new GrimRoustabout());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @CardUsed({ExperimentOne.class})
    @DisplayName("The unleash counter is included when checking evolve on entry")
    void unleashedEntryTriggersEvolve() {
        Permanent experiment = addCreatureReady(player1, new ExperimentOne());

        castRoustabout(true);
        resolveAllTriggers();

        assertThat(experiment.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Removing its last +1/+1 counter allows it to block again")
    void blocksAfterLastCounterRemoved() {
        castRoustabout(true);
        Permanent roustabout = findPermanent(player1, "Grim Roustabout");
        roustabout.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        addCreatureReady(player2, new DrudgeBeetle());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));

        assertThat(roustabout.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Two generic mana cannot pay the black portion of regeneration")
    void cannotRegenerateWithoutBlackMana() {
        addCreatureReady(player1, new GrimRoustabout());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    private void castRoustabout(boolean unleash) {
        harness.setHand(player1, List.of(new GrimRoustabout()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, unleash);
    }
}
