package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AjanisAnguish.class, GrizzlyBears.class})
class AjanisAnguishTest extends BaseCardTest {

    @Test
    @DisplayName("Enters trigger deals X damage to a player")
    void dealsXDamageToPlayer() {
        harness.setLife(player2, 20);
        castAnguish(4, player2.getId());

        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
        harness.assertOnBattlefield(player1, "Ajani's Anguish");
    }

    @Test
    @DisplayName("Enters trigger can destroy a creature")
    void dealsXDamageToCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castAnguish(2, bears.getId());

        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Creatures you control have trample, opponents' creatures don't")
    void grantsTrampleToOwnCreatures() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLife(player2, 20);
        castAnguish(0, player2.getId());

        assertThat(gqs.hasKeyword(gd, own, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, theirs, Keyword.TRAMPLE)).isFalse();
    }

    private void castAnguish(int x, UUID targetId) {
        harness.setHand(player1, List.of(new AjanisAnguish()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, x);
        harness.castCreature(player1, 0, x, targetId);
        resolveAllTriggers();
    }
}
