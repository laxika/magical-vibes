package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.b.BearCub;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GhaltaTheUnstoppable.class, BearCub.class})
class GhaltaTheUnstoppableTest extends BaseCardTest {

    @Test
    @DisplayName("Costs full {8}{G} with no creatures you control")
    void costsFullAmountWithoutCreatures() {
        harness.setHand(player1, List.of(new GhaltaTheUnstoppable()));
        harness.addMana(player1, ManaColor.GREEN, 8);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Costs less by the greatest power, not the total power, among creatures you control")
    void reducesByGreatestPower() {
        Permanent big = harness.addToBattlefieldAndReturn(player1, new BearCub());
        PermanentGrants.setPowerBoost(gd, big, 2);
        harness.addToBattlefield(player1, new BearCub());
        harness.setHand(player1, List.of(new GhaltaTheUnstoppable()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Greatest power below needed amount leaves the spell unaffordable")
    void greatestPowerDoesNotSum() {
        harness.addToBattlefield(player1, new BearCub());
        harness.addToBattlefield(player1, new BearCub());
        harness.setHand(player1, List.of(new GhaltaTheUnstoppable()));
        harness.addMana(player1, ManaColor.GREEN, 6);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Opponent's creatures do not reduce the cost")
    void ignoresOpponentsCreatures() {
        harness.addToBattlefield(player2, new BearCub());
        harness.setHand(player1, List.of(new GhaltaTheUnstoppable()));
        harness.addMana(player1, ManaColor.GREEN, 8);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Reduction cannot reduce the green mana requirement")
    void cannotReduceColoredMana() {
        harness.addToBattlefield(player1, new GhaltaTheUnstoppable());
        harness.setHand(player1, List.of(new GhaltaTheUnstoppable()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Other creatures you control have trample; opponent's creatures do not")
    void grantsTrampleToOtherCreaturesYouControl() {
        harness.addToBattlefield(player1, new GhaltaTheUnstoppable());
        Permanent own = harness.addToBattlefieldAndReturn(player1, new BearCub());
        Permanent opp = harness.addToBattlefieldAndReturn(player2, new BearCub());

        assertThat(gqs.hasKeyword(gd, own, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opp, Keyword.TRAMPLE)).isFalse();
    }
}
