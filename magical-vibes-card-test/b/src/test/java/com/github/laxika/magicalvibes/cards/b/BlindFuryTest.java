package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AvatarOfMight;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KjeldoranRoyalGuard;
import com.github.laxika.magicalvibes.cards.m.MarosGoneNuts;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

@CardUsed({BlindFury.class, AvatarOfMight.class, GiantSpider.class, GrizzlyBears.class, KjeldoranRoyalGuard.class,
        MarosGoneNuts.class})
class BlindFuryTest extends BaseCardTest {

    private void castBlindFury() {
        harness.castFromHand(player1, new BlindFury(), "{2}{R}{R}");
        harness.passBothPriorities();
    }

    private Permanent addAttacker(Card card) {
        return addCreatureReady(player2, card);
    }

    private void resolveOpponentCombat(Permanent attacker, Permanent blocker) {
        attacker.setAttacking(true);
        if (blocker != null) {
            blocker.setBlocking(true);
            blockAttackerAt(blocker, 0);
        }
        resolveCombat(player2);
    }

    @Test
    @DisplayName("Maro's Gone Nuts upgrades Blind Fury's doubling of combat damage to creatures")
    void marosGoneNutsUpgradesTheDoubling() {
        harness.addToBattlefield(player1, new MarosGoneNuts());
        Permanent attacker = addAttacker(new GrizzlyBears());
        Permanent blocker = addCreatureReady(player1, new KjeldoranRoyalGuard());
        castBlindFury();

        resolveOpponentCombat(attacker, blocker);

        harness.assertInGraveyard(player1, "Kjeldoran Royal Guard");
    }

    @Test
    @DisplayName("Two Blind Furys quadruple combat damage to creatures")
    void multipleCopiesMultiplyDamage() {
        Permanent attacker = addAttacker(new AvatarOfMight());
        Permanent blocker = addCreatureReady(player1, new GrizzlyBears());
        castBlindFury();
        castBlindFury();

        resolveOpponentCombat(attacker, blocker);

        harness.assertInGraveyard(player2, "Avatar of Might");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Creatures entering after resolution also deal and receive doubled combat damage")
    void doublesDamageForLaterCreatures() {
        castBlindFury();
        Permanent attacker = addAttacker(new GiantSpider());
        Permanent blocker = addCreatureReady(player1, new GiantSpider());

        resolveOpponentCombat(attacker, blocker);

        harness.assertInGraveyard(player1, "Giant Spider");
        harness.assertInGraveyard(player2, "Giant Spider");
    }

    @Test
    @DisplayName("A trampler entering after resolution retains trample and doubles only creature damage")
    void laterTramplerKeepsTrample() {
        harness.setLife(player1, 20);
        castBlindFury();
        Permanent attacker = addAttacker(new AvatarOfMight());
        Permanent blocker = addCreatureReady(player1, new GiantSpider());

        resolveOpponentCombat(attacker, blocker);
        harness.handleCombatDamageAssigned(player2, 0, Map.of(
                blocker.getId(), 4,
                player1.getId(), 4));

        harness.assertLife(player1, 16);
        harness.assertInGraveyard(player1, "Giant Spider");
        harness.assertNotInGraveyard(player2, "Avatar of Might");
    }

    @Test
    @DisplayName("Combat damage dealt to a blocking creature is doubled")
    void doublesCombatDamageToBlocker() {
        Permanent attacker = addAttacker(new GrizzlyBears());
        Permanent blocker = addCreatureReady(player1, new GiantSpider());
        castBlindFury();

        resolveOpponentCombat(attacker, blocker);

        harness.assertInGraveyard(player1, "Giant Spider");
    }

    @Test
    @DisplayName("Combat damage dealt by a blocking creature is also doubled")
    void doublesCombatDamageToAttackingCreature() {
        Permanent attacker = addAttacker(new GiantSpider());
        Permanent blocker = addCreatureReady(player1, new GiantSpider());
        castBlindFury();

        resolveOpponentCombat(attacker, blocker);

        harness.assertInGraveyard(player1, "Giant Spider");
        harness.assertInGraveyard(player2, "Giant Spider");
    }

    @Test
    @DisplayName("Without Blind Fury a 2/2 attacker does not kill a 2/4 blocker")
    void blockerSurvivesWithoutBlindFury() {
        Permanent attacker = addAttacker(new GrizzlyBears());
        Permanent blocker = addCreatureReady(player1, new GiantSpider());

        resolveOpponentCombat(attacker, blocker);

        harness.assertNotInGraveyard(player1, "Giant Spider");
    }

    @Test
    @DisplayName("Combat damage dealt to a player is not doubled")
    void doesNotDoubleDamageToPlayers() {
        harness.setLife(player1, 20);
        Permanent attacker = addAttacker(new GrizzlyBears());
        castBlindFury();

        resolveOpponentCombat(attacker, null);

        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("All creatures lose trample, so a blocked trampler assigns nothing to the player")
    void stripsTrample() {
        harness.setLife(player1, 20);
        Permanent attacker = addAttacker(new AvatarOfMight());
        Permanent blocker = addCreatureReady(player1, new GrizzlyBears());
        castBlindFury();

        resolveOpponentCombat(attacker, blocker);

        harness.assertLife(player1, 20);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("The damage doubling wears off at end of turn")
    void wearsOffAtEndOfTurn() {
        Permanent attacker = addAttacker(new GrizzlyBears());
        Permanent blocker = addCreatureReady(player1, new GiantSpider());
        castBlindFury();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.UPKEEP);

        resolveOpponentCombat(attacker, blocker);

        harness.assertNotInGraveyard(player1, "Giant Spider");
    }

    @Test
    @DisplayName("Trample returns when Blind Fury expires at end of turn")
    void trampleReturnsAtEndOfTurn() {
        harness.setLife(player1, 20);
        Permanent attacker = addAttacker(new AvatarOfMight());
        Permanent blocker = addCreatureReady(player1, new GrizzlyBears());
        castBlindFury();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.UPKEEP);

        resolveOpponentCombat(attacker, blocker);
        harness.handleCombatDamageAssigned(player2, 0, Map.of(
                blocker.getId(), 2,
                player1.getId(), 6));

        harness.assertLife(player1, 14);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }
}
