package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plateau;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Flashfires.class, GrizzlyBears.class, Island.class, Mountain.class, Plains.class, Plateau.class})
class FlashfiresTest extends BaseCardTest {

    @Test
    @DisplayName("Casting puts it on the stack")
    void castingPutsOnStack() {
        harness.castFromHand(player1, new Flashfires(), "{3}{R}");

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(entry.getCard()).isInstanceOf(Flashfires.class);
    }

    @Test
    @DisplayName("Destroys all Plains controlled by both players")
    void destroysAllPlains() {
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player2, new Plains());
        castFlashfiresAndResolve();

        harness.assertNotOnBattlefield(player1, "Plains");
        harness.assertNotOnBattlefield(player2, "Plains");
        harness.assertInGraveyard(player1, "Plains");
        harness.assertInGraveyard(player2, "Plains");
    }

    @Test
    @DisplayName("Does not destroy other lands or creatures")
    void doesNotDestroyNonPlains() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player1, new GrizzlyBears());
        castFlashfiresAndResolve();

        harness.assertOnBattlefield(player1, "Mountain");
        harness.assertOnBattlefield(player1, "Island");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Destroys nonbasic lands with the Plains subtype")
    void destroysNonbasicPlains() {
        harness.addToBattlefield(player1, new Plateau());
        castFlashfiresAndResolve();

        harness.assertNotOnBattlefield(player1, "Plateau");
        harness.assertInGraveyard(player1, "Plateau");
    }

    @Test
    @DisplayName("Indestructible Plains survives Flashfires")
    void indestructiblePlainsSurvives() {
        Permanent plains = harness.addToBattlefieldAndReturn(player2, new Plains());
        PermanentGrants.keywordUntilEndOfTurn(gd, plains, Keyword.INDESTRUCTIBLE);

        castFlashfiresAndResolve();

        harness.assertOnBattlefield(player2, "Plains");
        harness.assertNotInGraveyard(player2, "Plains");
    }

    @Test
    @DisplayName("Regeneration shields save Plains from Flashfires")
    void regenerationShieldsSavePlains() {
        Permanent plains = harness.addToBattlefieldAndReturn(player2, new Plains());
        WaitingEffects.addRegenerationShields(gd, plains.getId(), 1);

        castFlashfiresAndResolve();

        harness.assertOnBattlefield(player2, "Plains");
        harness.assertNotInGraveyard(player2, "Plains");
    }

    @Test
    @DisplayName("Flashfires goes to graveyard after resolving")
    void goesToGraveyardAfterResolving() {
        castFlashfiresAndResolve();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Flashfires");
    }

    @Test
    @DisplayName("Protected Plains survive while other Plains are destroyed")
    void protectedPlainsDoNotPreventOtherPlainsFromBeingDestroyed() {
        Permanent indestructible = harness.addToBattlefieldAndReturn(player1, new Plains());
        PermanentGrants.keywordUntilEndOfTurn(gd, indestructible, Keyword.INDESTRUCTIBLE);
        Permanent regenerating = harness.addToBattlefieldAndReturn(player2, new Plains());
        WaitingEffects.addRegenerationShields(gd, regenerating.getId(), 1);
        harness.addToBattlefield(player1, new Plateau());
        harness.addToBattlefield(player2, new Plateau());
        harness.addToBattlefield(player2, new Island());

        castFlashfiresAndResolve();

        harness.assertOnBattlefield(player1, "Plains");
        harness.assertOnBattlefield(player2, "Plains");
        harness.assertNotInGraveyard(player1, "Plains");
        harness.assertNotInGraveyard(player2, "Plains");
        assertThat(regenerating.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(regenerating.getId())).isZero();
        harness.assertNotOnBattlefield(player1, "Plateau");
        harness.assertNotOnBattlefield(player2, "Plateau");
        harness.assertInGraveyard(player1, "Plateau");
        harness.assertInGraveyard(player2, "Plateau");
        harness.assertOnBattlefield(player2, "Island");
    }

    private void castFlashfiresAndResolve() {
        harness.castFromHand(player1, new Flashfires(), "{3}{R}");
        harness.passBothPriorities();
    }
}
