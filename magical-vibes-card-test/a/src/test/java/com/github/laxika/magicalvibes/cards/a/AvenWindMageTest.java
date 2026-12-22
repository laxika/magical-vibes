package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Ponder;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AvenWindMage.class, Shock.class, Ponder.class, GrizzlyBears.class, Cancel.class})
class AvenWindMageTest extends BaseCardTest {

    private Permanent addMage() {
        Permanent mage = harness.addToBattlefieldAndReturn(player1, new AvenWindMage());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        return mage;
    }

    @Test
    @DisplayName("Gets +1/+1 when you cast an instant")
    void instantSpellPumps() {
        Permanent mage = addMage();

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, mage)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, mage)).isEqualTo(1);
    }

    @Test
    @DisplayName("Gets +1/+1 when you cast a sorcery")
    void sorcerySpellPumps() {
        Permanent mage = addMage();

        harness.setHand(player1, List.of(new Ponder()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, mage)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, mage)).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not trigger when you cast a creature spell")
    void creatureSpellDoesNotTrigger() {
        Permanent mage = addMage();

        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, mage)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, mage)).isEqualTo(0);
    }

    @Test
    @DisplayName("Opponent's instant does not pump the mage")
    void opponentInstantDoesNotTrigger() {
        Permanent mage = addMage();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, mage)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, mage)).isZero();
    }

    @Test
    @DisplayName("Each cast pumps the mage before the spell resolves and bonuses expire")
    void repeatedCastsAccumulateUntilEndOfTurn() {
        Permanent mage = addMage();
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, player2.getId());
        assertThat(PermanentGrants.powerBoostOf(gd, mage)).isZero();
        harness.passBothPriorities();
        assertThat(PermanentGrants.powerBoostOf(gd, mage)).isEqualTo(1);
        harness.assertLife(player2, 20);
        harness.passBothPriorities();
        harness.assertLife(player2, 18);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        assertThat(PermanentGrants.powerBoostOf(gd, mage)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, mage)).isEqualTo(2);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();
        assertThat(PermanentGrants.powerBoostOf(gd, mage)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, mage)).isZero();
    }

    @Test
    @DisplayName("The ability still resolves when the spell that triggered it is countered")
    void counteredSpellStillPumps() {
        Permanent mage = addMage();
        Shock shock = new Shock();
        harness.setHand(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, shock.getId());
        harness.assertInGraveyard(player1, "Shock");
        assertThat(PermanentGrants.powerBoostOf(gd, mage)).isZero();

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player2, 20);
        assertThat(PermanentGrants.powerBoostOf(gd, mage)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, mage)).isEqualTo(1);
    }

    @Test
    @DisplayName("The ability does nothing when the mage dies in response, and the spell still resolves")
    void mageDiesInResponse() {
        Permanent mage = addMage();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, mage.getId());
        harness.assertInGraveyard(player1, "Aven Wind Mage");

        harness.passBothPriorities();
        harness.assertLife(player2, 20);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player2, 18);
        harness.assertNotOnBattlefield(player1, "Aven Wind Mage");
    }

    @Test
    @DisplayName("Controller's instant pumps the mage during the opponent's turn")
    void instantDuringOpponentTurnTriggers() {
        Permanent mage = addMage();
        harness.forceActivePlayer(player2);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, mage)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, mage)).isEqualTo(1);
    }
}
