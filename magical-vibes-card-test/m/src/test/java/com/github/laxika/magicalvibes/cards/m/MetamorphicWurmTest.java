package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;


@CardUsed(MetamorphicWurm.class)
class MetamorphicWurmTest extends BaseCardTest {

    @Test
    @DisplayName("Remains 3/3 with fewer than seven cards in its controller's graveyard")
    void noBoostBelowThreshold() {
        harness.setGraveyard(player1, createGraveyard(6));
        Permanent wurm = harness.addToBattlefieldAndReturn(player1, new MetamorphicWurm());

        assertPowerToughness(wurm, 3, 3);
    }

    @Test
    @DisplayName("Gets +4/+4 with seven cards in its controller's graveyard")
    void getsBoostAtThreshold() {
        harness.setGraveyard(player1, createGraveyard(7));
        Permanent wurm = harness.addToBattlefieldAndReturn(player1, new MetamorphicWurm());

        assertPowerToughness(wurm, 7, 7);
    }

    @Test
    @DisplayName("Keeps +4/+4 with more than seven cards in its controller's graveyard")
    void getsBoostAboveThreshold() {
        harness.setGraveyard(player1, createGraveyard(8));
        Permanent wurm = harness.addToBattlefieldAndReturn(player1, new MetamorphicWurm());

        assertPowerToughness(wurm, 7, 7);
    }

    @Test
    @DisplayName("Cards in an opponent's graveyard do not enable the boost")
    void opponentGraveyardDoesNotCount() {
        harness.setGraveyard(player2, createGraveyard(7));
        Permanent wurm = harness.addToBattlefieldAndReturn(player1, new MetamorphicWurm());

        assertPowerToughness(wurm, 3, 3);
    }

    @Test
    @DisplayName("Gains and loses the boost as its controller's graveyard crosses the threshold")
    void boostUpdatesWhenGraveyardChanges() {
        harness.setGraveyard(player1, createGraveyard(6));
        Permanent wurm = harness.addToBattlefieldAndReturn(player1, new MetamorphicWurm());
        assertPowerToughness(wurm, 3, 3);

        harness.setGraveyard(player1, createGraveyard(7));
        assertPowerToughness(wurm, 7, 7);

        harness.setGraveyard(player1, createGraveyard(6));
        assertPowerToughness(wurm, 3, 3);
    }

    @Test
    @DisplayName("Multiple Wurms each receive only their own threshold bonus")
    void thresholdBonusDoesNotStackAcrossWurms() {
        harness.setGraveyard(player1, createGraveyard(7));
        Permanent first = harness.addToBattlefieldAndReturn(player1, new MetamorphicWurm());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new MetamorphicWurm());
        Permanent opposing = harness.addToBattlefieldAndReturn(player2, new MetamorphicWurm());

        assertPowerToughness(first, 7, 7);
        assertPowerToughness(second, 7, 7);
        assertPowerToughness(opposing, 3, 3);
    }

    @Test
    @DisplayName("Threshold follows the current controller rather than the original controller")
    void thresholdUpdatesAfterControlChanges() {
        harness.setGraveyard(player1, createGraveyard(7));
        harness.setGraveyard(player2, createGraveyard(6));
        Permanent wurm = harness.addToBattlefieldAndReturn(player1, new MetamorphicWurm());
        assertPowerToughness(wurm, 7, 7);

        gd.playerBattlefields.get(player1.getId()).remove(wurm);
        gd.playerBattlefields.get(player2.getId()).add(wurm);
        assertPowerToughness(wurm, 3, 3);

        harness.setGraveyard(player2, createGraveyard(7));
        assertPowerToughness(wurm, 7, 7);
    }

    private List<Card> createGraveyard(int count) {
        List<Card> graveyard = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            graveyard.add(new MetamorphicWurm());
        }
        return graveyard;
    }
}
