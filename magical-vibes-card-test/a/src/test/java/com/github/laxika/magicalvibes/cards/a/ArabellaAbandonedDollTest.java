package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.i.IsshinTwoHeavensAsOne;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GuulDrazVampire;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

@CardUsed({ArabellaAbandonedDoll.class, GrizzlyBears.class, GuulDrazVampire.class, HillGiant.class, Unsummon.class,
        IsshinTwoHeavensAsOne.class})
class ArabellaAbandonedDollTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking deals damage and gains life equal to the number of creatures you control with power 2 or less")
    void attackingDealsDamageAndGainsLifeForSmallCreaturesYouControl() {
        harness.setLife(player1, 10);
        harness.setLife(player2, 20);
        addCreatureReady(player1, new ArabellaAbandonedDoll());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new HillGiant());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        harness.assertLife(player1, 12);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Counts your creatures that aren't attacking but not creatures an opponent controls")
    void countsOnlyControlledCreaturesIncludingNonattackingCreatures() {
        harness.setLife(player1, 10);
        addCreatureReady(player1, new ArabellaAbandonedDoll());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        harness.assertLife(player1, 12);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Counts creatures by their power as the ability resolves")
    void countsCurrentPowerWhenTriggerResolves() {
        harness.setLife(player1, 10);
        Permanent arabella = addCreatureReady(player1, new ArabellaAbandonedDoll());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        PermanentGrants.setPowerBoost(gd, arabella, 2);
        PermanentGrants.setPowerBoost(gd, bears, 1);
        PermanentGrants.setPowerBoost(gd, giant, -4);
        resolveAllTriggers();

        harness.assertLife(player1, 11);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Still resolves after Arabella leaves the battlefield, without counting Arabella")
    void resolvesAfterArabellaLeavesAndDoesNotCountItsLastKnownPower() {
        harness.setLife(player1, 10);
        Permanent arabella = addCreatureReady(player1, new ArabellaAbandonedDoll());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        harness.castAndResolveInstant(player1, 0, arabella.getId());
        resolveAllTriggers();

        harness.assertInHand(player1, "Arabella, Abandoned Doll");
        harness.assertLife(player1, 11);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Deals no damage and gains no life when you control no creature with power 2 or less")
    void dealsNoDamageAndGainsNoLifeWhenNoControlledCreatureQualifies() {
        harness.setLife(player1, 10);
        Permanent arabella = addCreatureReady(player1, new ArabellaAbandonedDoll());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        PermanentGrants.setPowerBoost(gd, arabella, 2);
        resolveAllTriggers();

        harness.assertLife(player1, 10);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Gains the same X life as the damage dealt when that damage raises a counted creature's power above 2")
    void determinesXOnlyOnce() {
        harness.setLife(player1, 10);
        harness.setLife(player2, 12);
        addCreatureReady(player1, new ArabellaAbandonedDoll());
        // 1/1 until an opponent has 10 or less life, then 3/2: the 2 damage switches the bonus on.
        harness.addToBattlefield(player1, new GuulDrazVampire());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            resolveAllTriggers();
        });

        harness.assertLife(player2, 10);
        harness.assertLife(player1, 12);
    }

    @Test
    @DisplayName("Doesn't trigger when another creature you control attacks without Arabella")
    void doesNotTriggerWhenOnlyAnotherCreatureAttacks() {
        harness.setLife(player1, 10);
        addCreatureReady(player1, new ArabellaAbandonedDoll());
        addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(1)));
        resolveAllTriggers();

        harness.assertLife(player1, 10);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("An ability that triggers an additional time counts X for itself as it resolves")
    void doubledTriggerCountsXAgain() {
        harness.setLife(player1, 10);
        harness.setLife(player2, 12);
        addCreatureReady(player1, new ArabellaAbandonedDoll());
        harness.addToBattlefield(player1, new GuulDrazVampire());
        harness.addToBattlefield(player1, new IsshinTwoHeavensAsOne());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            resolveAllTriggers();
        });

        // 2 first (Arabella and the Vampire), then 1, as the Vampire is 3/2 with the opponent at 10 life.
        harness.assertLife(player2, 9);
        harness.assertLife(player1, 13);
    }
}
