package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.v.VolcanicIsland;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@CardUsed({Boil.class, GrizzlyBears.class, Island.class, Mountain.class, Plains.class, VolcanicIsland.class})
class BoilTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys all Islands controlled by both players")
    void destroysAllIslands() {
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player2, new Island());
        castBoilAndResolve();

        harness.assertNotOnBattlefield(player1, "Island");
        harness.assertNotOnBattlefield(player2, "Island");
        harness.assertInGraveyard(player1, "Island");
        harness.assertInGraveyard(player2, "Island");
    }

    @Test
    @DisplayName("Does not destroy other lands or creatures")
    void doesNotDestroyNonIslands() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.castFromHand(player1, new Boil(), "{3}{R}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Mountain");
        harness.assertOnBattlefield(player1, "Plains");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Destroys nonbasic lands with the Island subtype")
    void destroysNonbasicIslands() {
        harness.addToBattlefield(player1, new VolcanicIsland());
        harness.castFromHand(player1, new Boil(), "{3}{R}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Volcanic Island");
        harness.assertInGraveyard(player1, "Volcanic Island");
    }

    @Test
    @DisplayName("Indestructible Islands survive Boil")
    void indestructibleIslandsSurvive() {
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        PermanentGrants.keywordUntilEndOfTurn(gd, island, Keyword.INDESTRUCTIBLE);
        harness.castFromHand(player1, new Boil(), "{3}{R}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Island");
        harness.assertNotInGraveyard(player1, "Island");
    }

    @Test
    @DisplayName("Regeneration shields save Islands from Boil")
    void regenerationShieldsSaveIslands() {
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        WaitingEffects.addRegenerationShields(gd, island.getId(), 1);
        harness.castFromHand(player1, new Boil(), "{3}{R}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Island");
        harness.assertNotInGraveyard(player1, "Island");
    }

    @Test
    @DisplayName("Indestructible Islands survive Boil")
    void indestructibleIslandSurvives() {
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        PermanentGrants.keywordUntilEndOfTurn(gd, island, Keyword.INDESTRUCTIBLE);

        castBoilAndResolve();

        harness.assertOnBattlefield(player2, "Island");
        harness.assertNotInGraveyard(player2, "Island");
    }

    @Test
    @DisplayName("Hexproof and shroud do not save Islands from untargeted destruction")
    void destroysIslandsWithHexproofAndShroud() {
        Permanent hexproofIsland = harness.addToBattlefieldAndReturn(player1, new Island());
        PermanentGrants.keywordUntilEndOfTurn(gd, hexproofIsland, Keyword.HEXPROOF);
        Permanent shroudIsland = harness.addToBattlefieldAndReturn(player2, new Island());
        PermanentGrants.keywordUntilEndOfTurn(gd, shroudIsland, Keyword.SHROUD);

        castBoilAndResolve();

        harness.assertNotOnBattlefield(player1, "Island");
        harness.assertNotOnBattlefield(player2, "Island");
        harness.assertInGraveyard(player1, "Island");
        harness.assertInGraveyard(player2, "Island");
    }

    @Test
    @DisplayName("Saving one Island with regeneration does not save other Islands")
    void regenerationOnlySavesShieldedIsland() {
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        WaitingEffects.addRegenerationShields(gd, island.getId(), 1);
        harness.addToBattlefield(player2, new Island());

        castBoilAndResolve();

        harness.assertOnBattlefield(player1, "Island");
        harness.assertNotInGraveyard(player1, "Island");
        harness.assertNotOnBattlefield(player2, "Island");
        harness.assertInGraveyard(player2, "Island");
    }

    private void castBoilAndResolve() {
        harness.castFromHand(player1, new Boil(), "{3}{R}");
        harness.passBothPriorities();
    }
}
