package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.w.WallOfAir;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GhaltaTheImmovable.class, GiantSpider.class, GrizzlyBears.class, WallOfAir.class})
class GhaltaTheImmovableTest extends BaseCardTest {

    @Test
    @DisplayName("Costs its full mana cost with no creatures")
    void fullCostWithNoCreatures() {
        harness.castFromHand(player1, new GhaltaTheImmovable(), "{8}{W}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Costs X less where X is the greatest toughness among creatures you control")
    void reducedByGreatestToughness() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GiantSpider());
        harness.castFromHand(player1, new GhaltaTheImmovable(), "{4}{W}");

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Ghalta the Immovable");
    }

    @Test
    @DisplayName("An opponent's creatures do not reduce the cost")
    void opponentsCreaturesDoNotReduce() {
        harness.addToBattlefield(player2, new GiantSpider());

        assertThatThrownBy(() -> harness.castFromHand(player1, new GhaltaTheImmovable(), "{4}{W}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Creatures you control with defender can attack")
    void defenderCreatureYouControlCanAttack() {
        Permanent wall = addCreatureReady(player1, new WallOfAir());
        harness.addToBattlefield(player1, new GhaltaTheImmovable());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThat(wall.isAttacking()).isTrue();
    }

    @Test
    @DisplayName("An opponent's Ghalta does not let your defenders attack")
    void opponentsGhaltaDoesNotApply() {
        addCreatureReady(player1, new WallOfAir());
        harness.addToBattlefield(player2, new GhaltaTheImmovable());

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("Your creatures with toughness greater than power assign combat damage equal to toughness")
    void toughnessAssignsCombatDamage() {
        Permanent ghalta = harness.addToBattlefieldAndReturn(player1, new GhaltaTheImmovable());
        Permanent spider = harness.addToBattlefieldAndReturn(player1, new GiantSpider());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentSpider = harness.addToBattlefieldAndReturn(player2, new GiantSpider());

        assertThat(gqs.getEffectiveCombatDamage(gd, ghalta)).isEqualTo(7);
        assertThat(gqs.getEffectiveCombatDamage(gd, spider)).isEqualTo(4);
        assertThat(gqs.getEffectiveCombatDamage(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveCombatDamage(gd, opponentSpider)).isEqualTo(2);
    }
}
