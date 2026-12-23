package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BlasphemousAct;
import com.github.laxika.magicalvibes.cards.c.CruelEdict;
import com.github.laxika.magicalvibes.cards.d.DeadWeight;
import com.github.laxika.magicalvibes.cards.f.FortressCrab;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JusticeStrike;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AbattoirGhoul.class, BlasphemousAct.class, CruelEdict.class, DeadWeight.class, FortressCrab.class,
        GrizzlyBears.class, JusticeStrike.class})
class AbattoirGhoulTest extends BaseCardTest {

    @Test
    @DisplayName("Gains life equal to dying creature's toughness when it kills in combat")
    void gainsLifeWhenKillingInCombat() {
        Permanent ghoul = harness.addToBattlefieldAndReturn(player1, new AbattoirGhoul());
        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        ghoul.setSummoningSick(false);
        ghoul.setAttacking(true);

        blocker.setSummoningSick(false);
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();

        // Pass through first strike damage, regular damage, and trigger resolution
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        // Grizzly Bears (toughness 2) should be dead
        harness.assertInGraveyard(player2, "Grizzly Bears");

        // Controller gains life equal to Grizzly Bears' toughness (2)
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore + 2);
    }

    @Test
    @DisplayName("Gains life equal to toughness when damaged creature dies later in the turn")
    void gainsLifeWhenDamagedCreatureDiesLater() {
        Permanent ghoul = harness.addToBattlefieldAndReturn(player1, new AbattoirGhoul());
        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new FortressCrab());
        ghoul.setSummoningSick(false);
        ghoul.setAttacking(true);

        blocker.setSummoningSick(false);
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();

        // Resolve first strike damage — blocker survives (3 damage on 6 toughness)
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Fortress Crab");

        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        // Now kill the blocker with Cruel Edict later in the turn
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new CruelEdict()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        // Pass 2: resolve triggered ability — gain life
        harness.passBothPriorities();

        // Blocker should be dead
        harness.assertInGraveyard(player2, "Fortress Crab");

        // Controller gains life equal to the dying creature's toughness (6)
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore + 6);
    }

    @Test
    @DisplayName("Does not gain life when a creature not damaged by it dies")
    void doesNotGainLifeForUndamagedCreature() {
        harness.addToBattlefield(player1, new AbattoirGhoul());
        harness.addToBattlefield(player2, new GrizzlyBears());

        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        // Kill the creature without Abattoir Ghoul dealing damage to it
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new CruelEdict()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.assertInGraveyard(player2, "Grizzly Bears");

        // No life gained — Abattoir Ghoul didn't damage the creature
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Life gain uses the dying creature's toughness including counters")
    void gainsLifeIncludingToughnessFromCounters() {
        Permanent ghoul = harness.addToBattlefieldAndReturn(player1, new AbattoirGhoul());
        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        blocker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        ghoul.setSummoningSick(false);
        ghoul.setAttacking(true);
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.passBothPriorities();

        harness.assertLife(player1, lifeBefore + 3);
        harness.assertOnBattlefield(player1, "Abattoir Ghoul");
    }

    @Test
    @DisplayName("Life gain uses the reduced toughness the damaged creature had as it died")
    void gainsLifeEqualToReducedLastKnownToughness() {
        Permanent crab = ghoulDamagesFortressCrab();
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        harness.setHand(player1, List.of(new DeadWeight(), new DeadWeight()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, crab.getId());
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Fortress Crab");

        // The second -2/-2 leaves a 6-toughness creature with toughness 2 and 3 damage
        harness.castEnchantment(player1, 0, crab.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Fortress Crab");
        resolveAllTriggers();

        harness.assertLife(player1, lifeBefore + 2);
    }

    @Test
    @DisplayName("Gains life when it dies at the same time as a creature it damaged")
    void gainsLifeWhenDyingSimultaneouslyWithDamagedCreature() {
        ghoulDamagesFortressCrab();
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        harness.setHand(player1, List.of(new BlasphemousAct()));
        harness.addMana(player1, ManaColor.RED, 7);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.assertInGraveyard(player1, "Abattoir Ghoul");
        harness.assertInGraveyard(player2, "Fortress Crab");
        resolveAllTriggers();

        harness.assertLife(player1, lifeBefore + 6);
    }

    @Test
    @DisplayName("Does not gain life when it left the battlefield before the damaged creature died")
    void doesNotGainLifeAfterGhoulHasDied() {
        ghoulDamagesFortressCrab();
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        harness.setHand(player1, List.of(new DeadWeight(), new CruelEdict()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castEnchantment(player1, 0, harness.getPermanentId(player1, "Abattoir Ghoul"));
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Abattoir Ghoul");

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.assertInGraveyard(player2, "Fortress Crab");
        resolveAllTriggers();

        harness.assertLife(player1, lifeBefore);
    }

    @Test
    @DisplayName("Does not gain life when the damaged creature dies on a later turn")
    void doesNotGainLifeWhenDamagedCreatureDiesOnLaterTurn() {
        ghoulDamagesFortressCrab();
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        harness.passUntil(player2, TurnStep.UPKEEP);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new CruelEdict()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.assertInGraveyard(player2, "Fortress Crab");
        resolveAllTriggers();

        harness.assertLife(player1, lifeBefore);
    }

    @Test
    @DisplayName("Gains life equal to its own toughness when it dies after dealing damage to itself")
    void gainsLifeWhenItDiesAfterDamagingItself() {
        Permanent ghoul = harness.addToBattlefieldAndReturn(player1, new AbattoirGhoul());
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        harness.setHand(player1, List.of(new JusticeStrike()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, ghoul.getId());
        harness.assertInGraveyard(player1, "Abattoir Ghoul");
        resolveAllTriggers();

        harness.assertLife(player1, lifeBefore + 2);
    }

    @Test
    @DisplayName("Doesn't trigger on its own death when it dealt no damage to itself")
    void doesNotGainLifeWhenItDiesWithoutDamagingItself() {
        ghoulDamagesFortressCrab();
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        harness.setHand(player1, List.of(new DeadWeight()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castEnchantment(player1, 0, harness.getPermanentId(player1, "Abattoir Ghoul"));
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Abattoir Ghoul");
        resolveAllTriggers();

        harness.assertLife(player1, lifeBefore);
    }

    /**
     * An attacking Abattoir Ghoul deals its first-strike damage to a blocking Fortress Crab, which survives it; the
     * game is then in player1's postcombat main phase.
     */
    private Permanent ghoulDamagesFortressCrab() {
        Permanent ghoul = addCreatureReady(player1, new AbattoirGhoul());
        Permanent crab = addCreatureReady(player2, new FortressCrab());
        ghoul.setAttacking(true);
        crab.setBlocking(true);
        crab.addBlockingTarget(0);
        resolveCombat();
        assertThat(crab.getMarkedDamage()).isEqualTo(3);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        return crab;
    }
}
