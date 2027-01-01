package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;


@CardUsed({SpurGrappler.class, Forest.class})
class SpurGrapplerTest extends BaseCardTest {

    @Test
    void getsBoostWithNoLands() {
        Permanent spurGrappler = addSpurGrappler();

        assertPowerToughness(spurGrappler, 4, 2);
    }

    @Test
    void losesBoostWithUntappedLand() {
        Permanent spurGrappler = addSpurGrappler();
        harness.addToBattlefield(player1, new Forest());

        assertPowerToughness(spurGrappler, 2, 1);
    }

    @Test
    void keepsBoostWithOnlyTappedLands() {
        Permanent spurGrappler = addSpurGrappler();
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        forest.tap();

        assertPowerToughness(spurGrappler, 4, 2);
    }

    @Test
    void updatesBoostWhenLandBecomesTappedOrUntapped() {
        Permanent spurGrappler = addSpurGrappler();
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());

        assertPowerToughness(spurGrappler, 2, 1);

        forest.tap();
        assertPowerToughness(spurGrappler, 4, 2);

        forest.untap();
        assertPowerToughness(spurGrappler, 2, 1);
    }

    @Test
    void opponentLandsDoNotAffectBoost() {
        Permanent spurGrappler = addSpurGrappler();
        harness.addToBattlefield(player2, new Forest());

        assertPowerToughness(spurGrappler, 4, 2);
    }

    @Test
    void oneUntappedLandPreventsBoostAmongTappedLands() {
        Permanent spurGrappler = addSpurGrappler();
        Permanent tappedForest = harness.addToBattlefieldAndReturn(player1, new Forest());
        tappedForest.tap();
        Permanent otherForest = harness.addToBattlefieldAndReturn(player1, new Forest());

        assertPowerToughness(spurGrappler, 2, 1);

        otherForest.tap();
        assertPowerToughness(spurGrappler, 4, 2);
    }

    @Test
    void untappedNonlandCreaturesDoNotPreventBoost() {
        Permanent spurGrappler = addSpurGrappler();
        Permanent otherGrappler = addSpurGrappler();
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        forest.tap();

        assertPowerToughness(spurGrappler, 4, 2);
        assertPowerToughness(otherGrappler, 4, 2);
    }

    @Test
    void eachGrapplerChecksItsOwnControllersLands() {
        Permanent spurGrappler = addSpurGrappler();
        Permanent opponentGrappler = harness.addToBattlefieldAndReturn(player2, new SpurGrappler());
        harness.addToBattlefield(player1, new Forest());

        assertPowerToughness(spurGrappler, 2, 1);
        assertPowerToughness(opponentGrappler, 4, 2);
    }

    private Permanent addSpurGrappler() {
        return harness.addToBattlefieldAndReturn(player1, new SpurGrappler());
    }
}
