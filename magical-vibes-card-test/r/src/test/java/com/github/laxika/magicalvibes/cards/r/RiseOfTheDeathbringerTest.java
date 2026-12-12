package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RiseOfTheDeathbringer.class, GrizzlyBears.class, HillGiant.class, Forest.class, Island.class})
class RiseOfTheDeathbringerTest extends BaseCardTest {

    private void castMode(int mode) {
        harness.setHand(player1, List.of(new RiseOfTheDeathbringer()));
        harness.addMana(player1, ManaColor.BLACK, 5);
        harness.castInstant(player1, 0, mode, null);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Draw mode draws cards equal to the greatest power among your creatures and loses that much life")
    void drawModeDrawsGreatestPower() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new HillGiant());
        harness.addToBattlefield(player2, new HillGiant());
        harness.setLibrary(player1, List.of(new Island(), new Forest(), new Island(), new Forest()));

        castMode(0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        harness.assertLife(player1, 17);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Draw mode loses life only for the cards actually drawn")
    void drawModeLosesLifeOnlyForCardsDrawn() {
        harness.addToBattlefield(player1, new HillGiant());
        harness.setLibrary(player1, List.of(new Island()));

        castMode(0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("Draw mode with no creatures draws nothing and loses no life")
    void drawModeWithNoCreatures() {
        harness.setLibrary(player1, List.of(new Island(), new Forest()));

        castMode(0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Sweep mode gives all creatures -3/-3, killing creatures of both players with toughness 3 or less")
    void sweepModeKillsSmallCreatures() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new HillGiant());
        harness.setLibrary(player1, List.of(new Island()));

        castMode(1);

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Hill Giant");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertLife(player1, 20);
    }
}
