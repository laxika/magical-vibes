package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.m.ManaReflection;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@CardUsed({DoublingCube.class, ManaReflection.class})
class DoublingCubeTest extends BaseCardTest {

    // ===== Mana ability resolves immediately (CR 605.1a, CR 605.3a) =====

    @Test
    @DisplayName("Doubling Cube doubles mana pool immediately as a mana ability")
    void doublesManaSingleColor() {
        harness.addToBattlefield(player1, new DoublingCube());
        harness.addMana(player1, ManaColor.GREEN, 7); // 3 to pay cost + 4 to double

        GameData gd = harness.getGameData();

        harness.activateAbility(player1, 0, null, null);

        // Mana ability — no stack entry
        assertThat(gd.stack).isEmpty();

        // 7 green - 3 for cost = 4 green, doubled = 8 green
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(8);
    }

    @Test
    @DisplayName("Doubling Cube doubles all colors of mana in the pool")
    void doublesMultipleColors() {
        harness.addToBattlefield(player1, new DoublingCube());
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.RED, 1);

        GameData gd = harness.getGameData();

        harness.activateAbility(player1, 0, null, null);

        // 3 generic mana paid from pool (engine picks which colors to spend)
        // After cost, remaining mana is doubled
        // Total before: 5W + 2U + 1R = 8, cost is {3}, so 5 left, doubled = 10
        int totalMana = gd.playerManaPools.get(player1.getId()).getTotal();
        assertThat(totalMana).isEqualTo(10);
    }

    @Test
    @DisplayName("Doubling Cube adds unrestricted mana for restricted mana that remains in the pool")
    void addsUnrestrictedManaForRestrictedPoolMana() {
        harness.addToBattlefield(player1, new DoublingCube());
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.ArtifactSpells().applyTo(pool, ManaColor.BLUE, 4);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, null, null);

        assertThat(pool.getRestrictedMana(ManaRestriction.ArtifactSpells.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(6);
    }

    @Test
    @DisplayName("Doubling Cube with empty pool after paying cost results in no additional mana")
    void doublingEmptyPoolAfterCost() {
        harness.addToBattlefield(player1, new DoublingCube());
        harness.addMana(player1, ManaColor.RED, 3); // exactly enough to pay {3}

        GameData gd = harness.getGameData();

        harness.activateAbility(player1, 0, null, null);

        // 3 red - 3 for cost = 0, doubled = 0
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Doubling Cube does not affect opponent's mana pool")
    void doesNotAffectOpponent() {
        harness.addToBattlefield(player1, new DoublingCube());
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.addMana(player2, ManaColor.GREEN, 3);

        GameData gd = harness.getGameData();

        harness.activateAbility(player1, 0, null, null);

        // Opponent's mana should be untouched
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isEqualTo(3);
    }

    // ===== Activation requirements =====

    @Test
    @DisplayName("Doubling Cube cannot be activated without enough mana")
    void cannotActivateWithoutMana() {
        harness.addToBattlefield(player1, new DoublingCube());
        harness.addMana(player1, ManaColor.GREEN, 2); // need 3

        assertThrows(IllegalStateException.class, () ->
                harness.activateAbility(player1, 0, null, null));
    }

    @Test
    @DisplayName("Doubling Cube cannot be activated twice in a turn because it requires tap")
    void cannotActivateTwice() {
        harness.addToBattlefield(player1, new DoublingCube());
        harness.addMana(player1, ManaColor.GREEN, 10);

        harness.activateAbility(player1, 0, null, null);

        // Second activation should fail — already tapped
        assertThrows(IllegalStateException.class, () ->
                harness.activateAbility(player1, 0, null, null));
    }

    @Test
    @DisplayName("Doubling Cube doubles colorless mana after paying its activation cost")
    void doublesColorlessMana() {
        var cube = harness.addToBattlefieldAndReturn(player1, new DoublingCube());
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(8);
        assertThat(cube.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Doubling Cube doubles each mana type independently")
    void doublesEveryManaType() {
        harness.addToBattlefield(player1, new DoublingCube());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.addMana(player1, ManaColor.RED, 4);
        harness.addMana(player1, ManaColor.GREEN, 4);
        ManaPool pool = gd.playerManaPools.get(player1.getId());

        harness.activateAbility(player1, 0, null, null);

        assertThat(pool.getTotal()).isEqualTo(40);
        for (ManaColor color : ManaColor.values()) {
            assertThat(pool.get(color)).isEven();
            assertThat(pool.get(color)).isLessThanOrEqualTo(color == ManaColor.COLORLESS ? 6 : 8);
        }
    }

    @Test
    @CardUsed({DoublingCube.class, ManaReflection.class})
    @DisplayName("Mana Reflection doubles the mana added by Doubling Cube")
    void manaReflectionDoublesNewMana() {
        harness.addToBattlefield(player1, new DoublingCube());
        harness.addToBattlefield(player1, new ManaReflection());
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(12);
        assertThat(gd.stack).isEmpty();
    }
}

