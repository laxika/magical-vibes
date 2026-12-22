package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ConsecrateLand;
import com.github.laxika.magicalvibes.cards.e.EvilPresence;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.t.TropicalIsland;
import com.github.laxika.magicalvibes.cards.y.YavimayaCradleOfGrowth;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@CardUsed({AcidRain.class, Forest.class, Island.class, GrizzlyBears.class, TropicalIsland.class,
        EvilPresence.class, ConsecrateLand.class, YavimayaCradleOfGrowth.class})
class AcidRainTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys every player's Forests and leaves other permanents")
    void destroysAllForestsAndLeavesOtherPermanents() {
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.castFromHand(player1, new AcidRain(), "{3}{U}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Forest");
        harness.assertNotOnBattlefield(player2, "Forest");
        harness.assertInGraveyard(player1, "Forest");
        harness.assertInGraveyard(player2, "Forest");
        harness.assertOnBattlefield(player1, "Island");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @CardUsed(TropicalIsland.class)
    @DisplayName("Destroys nonbasic lands that have the Forest type among others")
    void destroysNonbasicForestsWithMultipleLandTypes() {
        harness.addToBattlefield(player1, new TropicalIsland());
        harness.addToBattlefield(player2, new TropicalIsland());
        harness.addToBattlefield(player2, new Island());

        harness.castFromHand(player1, new AcidRain(), "{3}{U}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Tropical Island");
        harness.assertNotOnBattlefield(player2, "Tropical Island");
        harness.assertInGraveyard(player1, "Tropical Island");
        harness.assertInGraveyard(player2, "Tropical Island");
        harness.assertOnBattlefield(player2, "Island");
    }

    @Test
    @DisplayName("Resolves and goes to the graveyard when there are no Forests")
    void resolvesWithoutAnyForests() {
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.castFromHand(player1, new AcidRain(), "{3}{U}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Island");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Acid Rain");
    }

    @Test
    @CardUsed(EvilPresence.class)
    @DisplayName("Does not destroy a land named Forest that has become a Swamp")
    void sparesForestThatLostItsForestType() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new EvilPresence());
        aura.setAttachedTo(forest.getId());

        harness.castFromHand(player1, new AcidRain(), "{3}{U}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Forest");
        harness.assertOnBattlefield(player1, "Evil Presence");
    }

    @Test
    @CardUsed(YavimayaCradleOfGrowth.class)
    @DisplayName("Destroys lands that are Forests only because of a continuous effect")
    void destroysLandsGrantedTheForestType() {
        harness.addToBattlefield(player1, new YavimayaCradleOfGrowth());
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player2, new Island());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.castFromHand(player1, new AcidRain(), "{3}{U}");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Yavimaya, Cradle of Growth");
        harness.assertInGraveyard(player1, "Island");
        harness.assertInGraveyard(player2, "Island");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @CardUsed(ConsecrateLand.class)
    @DisplayName("Does not destroy an indestructible Forest")
    void sparesIndestructibleForest() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new ConsecrateLand());
        aura.setAttachedTo(forest.getId());
        harness.addToBattlefield(player1, new Forest());

        harness.castFromHand(player1, new AcidRain(), "{3}{U}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Forest");
        harness.assertOnBattlefield(player2, "Consecrate Land");
        harness.assertInGraveyard(player1, "Forest");
    }
}
