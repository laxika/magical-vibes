package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed(AncientCopperDragon.class)
class AncientCopperDragonTest extends BaseCardTest {

    @Test
    @DisplayName("A combat-damage roll creates a number of Treasures equal to the result")
    void createsTreasuresEqualToRollResult() {
        attackWithRoll(12);

        assertThat(countPermanents(player1, "Treasure")).isEqualTo(12);
    }

    @Test
    @DisplayName("A result of one creates one Treasure")
    void minimumRollCreatesOneTreasure() {
        attackWithRoll(1);

        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
    }

    @Test
    @DisplayName("A result of twenty creates twenty Treasures")
    void maximumRollCreatesTwentyTreasures() {
        attackWithRoll(20);

        assertThat(countPermanents(player1, "Treasure")).isEqualTo(20);
    }

    private void attackWithRoll(int result) {
        harness.forceDieRolls(result);
        addCreatureReady(player1, new AncientCopperDragon());
        declareAttackers(List.of(0));
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Combat damage to a creature does not create Treasures")
    void blockedDragonDoesNotCreateTreasures() {
        addCreatureReady(player1, new AncientCopperDragon());
        addCreatureReady(player2, new AncientCopperDragon());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        resolveAllTriggers();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Ancient Copper Dragon");
        harness.assertInGraveyard(player2, "Ancient Copper Dragon");
        assertThat(countPermanents(player1, "Treasure")).isZero();
        assertThat(countPermanents(player2, "Treasure")).isZero();
        assertThat(harness.diceRolled()).isEmpty();
    }

    @Test
    @DisplayName("The defending player receives no Treasures from the attacker's trigger")
    void treasuresBelongToTriggerController() {
        harness.forceDieRolls(9);
        addCreatureReady(player2, new AncientCopperDragon());

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();

        harness.assertLife(player1, 14);
        assertThat(countPermanents(player2, "Treasure")).isEqualTo(9);
        assertThat(countPermanents(player1, "Treasure")).isZero();
        assertThat(findPermanents(player2, "Treasure")).allSatisfy(treasure ->
                assertThat(treasure.isTapped()).isFalse());
    }

    @Test
    @DisplayName("The combat-damage trigger resolves after its source leaves the battlefield")
    void triggerResolvesWithoutSource() {
        harness.forceDieRolls(10);
        var dragon = addCreatureReady(player1, new AncientCopperDragon());

        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> {
            harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
            harness.forceStep(TurnStep.COMBAT_DAMAGE);
            harness.resolveCombatDamage();
            harness.assertLife(player2, 14);
            assertThat(gd.stack).hasSize(1);
            assertThat(countPermanents(player1, "Treasure")).isZero();
            gd.playerBattlefields.get(player1.getId()).remove(dragon);
            gd.playerGraveyards.get(player1.getId()).add(dragon.getCard());
            resolveAllTriggers();

            assertThat(countPermanents(player1, "Treasure")).isEqualTo(10);
            assertThat(countPermanents(player2, "Treasure")).isZero();
        });
    }

    @Test
    @DisplayName("Two Dragons dealing combat damage together each make their own roll")
    void eachDragonRollsSeparately() {
        harness.forceDieRolls(3, 15);
        addCreatureReady(player1, new AncientCopperDragon());
        addCreatureReady(player1, new AncientCopperDragon());

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();

        harness.assertLife(player2, 8);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(18);
        assertThat(countPermanents(player2, "Treasure")).isZero();
    }
}
