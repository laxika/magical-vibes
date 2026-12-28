package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.v.VolcanicIsland;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BoilingSeas.class, GrizzlyBears.class, Island.class, Mountain.class, Plains.class, VolcanicIsland.class})
class BoilingSeasTest extends BaseCardTest {

    @Test
    @DisplayName("Casting puts it on the stack")
    void castingPutsOnStack() {
        harness.castFromHand(player1, new BoilingSeas(), "{3}{R}");

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(entry.getCard()).isInstanceOf(BoilingSeas.class);
    }

    @Test
    @DisplayName("Destroys all Islands controlled by both players")
    void destroysAllIslands() {
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player2, new Island());
        harness.castFromHand(player1, new BoilingSeas(), "{3}{R}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Island");
        harness.assertNotOnBattlefield(player2, "Island");
        harness.assertInGraveyard(player1, "Island");
        harness.assertInGraveyard(player2, "Island");
    }

    @Test
    @DisplayName("Destroys nonbasic lands with the Island subtype")
    void destroysNonbasicIslands() {
        harness.addToBattlefield(player1, new VolcanicIsland());
        harness.castFromHand(player1, new BoilingSeas(), "{3}{R}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Volcanic Island");
        harness.assertInGraveyard(player1, "Volcanic Island");
    }

    @Test
    @DisplayName("Does not destroy other lands or creatures")
    void doesNotDestroyNonIslands() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.castFromHand(player1, new BoilingSeas(), "{3}{R}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Mountain");
        harness.assertOnBattlefield(player1, "Plains");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Boiling Seas goes to graveyard after resolving")
    void goesToGraveyardAfterResolving() {
        harness.castFromHand(player1, new BoilingSeas(), "{3}{R}");
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Boiling Seas");
    }

    @Test
    @DisplayName("An indestructible Island survives while other Islands are destroyed")
    void indestructibleIslandSurvives() {
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        PermanentGrants.keywordUntilEndOfTurn(gd, island, Keyword.INDESTRUCTIBLE);
        harness.addToBattlefield(player2, new Island());

        harness.castFromHand(player1, new BoilingSeas(), "{3}{R}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Island");
        harness.assertNotInGraveyard(player1, "Island");
        harness.assertNotOnBattlefield(player2, "Island");
        harness.assertInGraveyard(player2, "Island");
    }

    @Test
    @DisplayName("An Island can regenerate from Boiling Seas")
    void islandCanRegenerate() {
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        WaitingEffects.addRegenerationShields(gd, island.getId(), 1);
        harness.addToBattlefield(player2, new Island());

        harness.castFromHand(player1, new BoilingSeas(), "{3}{R}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Island");
        harness.assertNotInGraveyard(player1, "Island");
        assertThat(gd.regenerationShieldCount(island.getId())).isZero();
        assertThat(island.isTapped()).isTrue();
        harness.assertNotOnBattlefield(player2, "Island");
        harness.assertInGraveyard(player2, "Island");
    }
}
