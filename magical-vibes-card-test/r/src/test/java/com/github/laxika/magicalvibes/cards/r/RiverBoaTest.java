package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({RiverBoa.class, GrizzlyBears.class, Island.class})
class RiverBoaTest extends BaseCardTest {

    @Test
    @DisplayName("Paying {G} grants a regeneration shield")
    void payGreenGrantsRegenerationShield() {
        Permanent boa = addCreatureReady(player1, new RiverBoa());
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(boa.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Regeneration cannot be activated with only colorless mana")
    void cannotActivateRegenerationWithOnlyColorlessMana() {
        addCreatureReady(player1, new RiverBoa());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Regeneration shield saves River Boa from lethal combat damage")
    void regenerationSavesFromLethalCombatDamage() {
        Permanent boa = addCreatureReady(player1, new RiverBoa());
        WaitingEffects.addRegenerationShields(gd, boa.getId(), 1);
        boa.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);
        blockAttackerAt(boa, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "River Boa");
        assertThat(boa.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(boa.getId())).isEqualTo(0);
        assertThat(boa.getMarkedDamage()).isZero();
        assertThat(boa.isBlocking()).isFalse();
    }

    @Test
    @DisplayName("River Boa dies in combat without a regeneration shield")
    void diesWithoutRegenerationShield() {
        Permanent boa = addCreatureReady(player1, new RiverBoa());
        boa.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);
        blockAttackerAt(boa, 0);

        resolveCombat(player2);

        harness.assertNotOnBattlefield(player1, "River Boa");
        harness.assertInGraveyard(player1, "River Boa");
    }

    @Test
    @CardUsed(Island.class)
    @DisplayName("Islandwalk prevents blocking while the defender controls an Island")
    void islandwalkPreventsBlockingWhenDefenderControlsIsland() {
        harness.addToBattlefield(player2, new Island());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player1, new RiverBoa());
        attacker.setAttacking(true);

        prepareDeclareBlockers(player1);

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(blockerIndex, attackerIndex))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked");
    }

    @Test
    @DisplayName("Islandwalk does not prevent blocking when the defender controls no Island")
    void islandwalkAllowsBlockingWithoutIsland() {
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player1, new RiverBoa());
        attacker.setAttacking(true);

        prepareDeclareBlockers(player1);

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIndex, attackerIndex)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Creating a regeneration shield does not tap River Boa")
    void creatingShieldDoesNotTapCreature() {
        Permanent boa = addCreatureReady(player1, new RiverBoa());
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(boa.isTapped()).isFalse();
        assertThat(gd.regenerationShieldCount(boa.getId())).isEqualTo(1);
        harness.assertOnBattlefield(player1, "River Boa");
    }

    @Test
    @DisplayName("A tapped River Boa with summoning sickness can activate regeneration")
    void tappedSummoningSickCreatureCanRegenerate() {
        harness.addToBattlefield(player1, new RiverBoa());
        Permanent boa = findPermanent(player1, "River Boa");
        boa.setSummoningSick(true);
        boa.tap();
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(boa.getId())).isEqualTo(1);
        assertThat(boa.isTapped()).isTrue();
    }

    @Test
    @DisplayName("An activated regeneration shield saves River Boa in combat")
    void activatedShieldSavesCreatureInCombat() {
        Permanent boa = addCreatureReady(player1, new RiverBoa());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        boa.setBlocking(true);
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);
        blockAttackerAt(boa, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "River Boa");
        harness.assertNotInGraveyard(player1, "River Boa");
        assertThat(boa.isTapped()).isTrue();
        assertThat(boa.getMarkedDamage()).isZero();
        assertThat(gd.regenerationShieldCount(boa.getId())).isZero();
        assertThat(boa.isBlocking()).isFalse();
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("An Island controlled by the attacker does not enable islandwalk")
    void attackersIslandDoesNotPreventBlocking() {
        harness.addToBattlefield(player1, new Island());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player1, new RiverBoa());
        attacker.setAttacking(true);

        prepareDeclareBlockers(player1);

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIndex, attackerIndex)));

        assertThat(blocker.isBlocking()).isTrue();
    }
}
