package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BearCub;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BearCub.class, Forest.class, MonstrousGrowth.class})
class MonstrousGrowthTest extends BaseCardTest {

    @Test
    @DisplayName("Gives the target creature +4/+4 until end of turn")
    void boostsTargetCreature() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new BearCub());
        harness.setHand(player1, List.of(new MonstrousGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveSorcery(player1, 0, bear.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isEqualTo(4);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isEqualTo(4);
    }

    @Test
    @DisplayName("Boost wears off at end of turn")
    void boostWearsOff() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new BearCub());
        harness.setHand(player1, List.of(new MonstrousGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveSorcery(player1, 0, bear.getId());
        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isEqualTo(4);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isZero();
    }

    @Test
    @DisplayName("Two copies stack their boosts on the same creature")
    void multipleBoostsAreCumulative() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new BearCub());
        Permanent otherBear = harness.addToBattlefieldAndReturn(player1, new BearCub());
        harness.setHand(player1, List.of(new MonstrousGrowth(), new MonstrousGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castAndResolveSorcery(player1, 0, bear.getId());
        harness.castAndResolveSorcery(player1, 0, bear.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isEqualTo(8);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isEqualTo(8);
        assertThat(PermanentGrants.powerBoostOf(gd, otherBear)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, otherBear)).isZero();
        harness.assertInGraveyard(player1, "Monstrous Growth");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can target a creature an opponent controls")
    void canTargetOpponentCreature() {
        Permanent opponentBear = harness.addToBattlefieldAndReturn(player2, new BearCub());
        harness.setHand(player1, List.of(new MonstrousGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveSorcery(player1, 0, opponentBear.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, opponentBear)).isEqualTo(4);
        assertThat(PermanentGrants.toughnessBoostOf(gd, opponentBear)).isEqualTo(4);
    }

    @Test
    @DisplayName("Does not boost a creature that leaves before resolution")
    void fizzlesIfTargetLeavesBeforeResolution() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new BearCub());
        harness.setHand(player1, List.of(new MonstrousGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castSorcery(player1, 0, bear.getId());
        gd.playerBattlefields.get(player1.getId()).remove(bear);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isZero();
        assertThat(gameLogContains("fizzles")).isTrue();
    }

    @Test
    @DisplayName("Cannot cast without enough mana")
    void cannotCastWithoutEnoughMana() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new BearCub());
        harness.setHand(player1, List.of(new MonstrousGrowth()));

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, bear.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNonCreature() {
        harness.addToBattlefield(player1, new BearCub());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new MonstrousGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, forest.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }
}
