package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KothTheGeomancer.class, Forest.class, Mountain.class})
class KothTheGeomancerTest extends BaseCardTest {

    @Test
    @DisplayName("A Mountain entering deals 1 damage to each opponent and adds {R}")
    void mountainDealsDamageAndAddsRed() {
        harness.addToBattlefield(player1, new KothTheGeomancer());
        harness.setHand(player1, List.of(new Mountain()));
        harness.setLife(player2, 20);

        harness.playLand(player1, 0);
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @DisplayName("A non-Mountain land deals 1 damage to each opponent but adds no mana")
    void nonMountainDealsDamageOnly() {
        harness.addToBattlefield(player1, new KothTheGeomancer());
        harness.setHand(player1, List.of(new Forest()));
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        harness.playLand(player1, 0);
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        harness.assertLife(player1, 20);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("An opponent's land does not trigger landfall")
    void opponentsLandDoesNotTrigger() {
        harness.addToBattlefield(player1, new KothTheGeomancer());
        harness.setHand(player2, List.of(new Mountain()));
        harness.forceActivePlayer(player2);

        harness.playLand(player2, 0);

        assertThat(gd.stack).isEmpty();
    }
}
