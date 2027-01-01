package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.ShallowGrave;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Abu Ja'far")
@CardUsed({AbuJafar.class, GrizzlyBears.class, ShallowGrave.class})
class AbuJafarTest extends BaseCardTest {

    @Test
    @DisplayName("When it dies attacking, it destroys every creature blocking it")
    void destroysAllBlockersWhenItDiesAttacking() {
        Permanent abu = addCreatureReady(player1, new AbuJafar());
        Permanent blockerOne = addCreatureReady(player2, new GrizzlyBears());
        WaitingEffects.addRegenerationShields(gd, blockerOne.getId(), 1);
        Permanent blockerTwo = addCreatureReady(player2, new GrizzlyBears());
        Permanent bystander = addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(player1,
                List.of(gd.playerBattlefields.get(player1.getId()).indexOf(abu)));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(gd.playerBattlefields.get(player2.getId()).indexOf(blockerOne),
                        gd.playerBattlefields.get(player1.getId()).indexOf(abu)),
                new BlockerAssignment(gd.playerBattlefields.get(player2.getId()).indexOf(blockerTwo),
                        gd.playerBattlefields.get(player1.getId()).indexOf(abu))));

        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Abu Ja'far");
        assertThat(countPermanents(player2, "Grizzly Bears")).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bystander);
    }

    @Test
    @DisplayName("When it dies blocking, it destroys the creature it blocked")
    void destroysCreatureItBlockedWhenItDiesBlocking() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent abu = addCreatureReady(player2, new AbuJafar());
        Permanent bystander = addCreatureReady(player1, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(player1,
                List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(gd.playerBattlefields.get(player2.getId()).indexOf(abu),
                        gd.playerBattlefields.get(player1.getId()).indexOf(attacker))));

        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Abu Ja'far");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bystander);
    }

    @Test
    @DisplayName("Dying outside combat does not destroy unrelated creatures")
    void deathOutsideCombatLeavesOtherCreaturesAlive() {
        Permanent abu = addCreatureReady(player1, new AbuJafar());
        Permanent friendly = addCreatureReady(player1, new GrizzlyBears());
        Permanent opposing = addCreatureReady(player2, new GrizzlyBears());

        abu.setMarkedDamage(1);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Abu Ja'far");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(friendly);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposing);
    }

    @Test
    @DisplayName("Dying after regeneration does not destroy a former blocker")
    void deathAfterRegenerationLeavesFormerBlockerAlive() {
        Permanent abu = addCreatureReady(player1, new AbuJafar());
        WaitingEffects.addRegenerationShields(gd, abu.getId(), 1);
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(player1,
                List.of(gd.playerBattlefields.get(player1.getId()).indexOf(abu)));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(blocker),
                gd.playerBattlefields.get(player1.getId()).indexOf(abu))));

        abu.setMarkedDamage(1);
        harness.runStateBasedActions();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(abu);
        assertThat(abu.isAttacking()).isFalse();
        assertThat(gd.stack).isEmpty();

        abu.setMarkedDamage(1);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Abu Ja'far");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(blocker);
    }

    @Test
    @DisplayName("Dying before combat damage still destroys the creature blocking it")
    void deathBeforeCombatDamageDestroysBlocker() {
        Permanent abu = addCreatureReady(player1, new AbuJafar());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        attackAndBlock(abu, blocker);

        abu.setMarkedDamage(1);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Abu Ja'far");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Does not destroy a blocker that regenerated out of combat before it died")
    void doesNotDestroyBlockerRemovedFromCombat() {
        Permanent abu = addCreatureReady(player1, new AbuJafar());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        WaitingEffects.addRegenerationShields(gd, blocker.getId(), 1);
        attackAndBlock(abu, blocker);

        blocker.setMarkedDamage(2);
        harness.runStateBasedActions();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(blocker);
        assertThat(blocker.isBlocking()).isFalse();

        abu.setMarkedDamage(1);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Abu Ja'far");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(blocker);
    }

    @Test
    @DisplayName("Does not destroy an attacker it blocked that regenerated out of combat before it died")
    void doesNotDestroyBlockedAttackerRemovedFromCombat() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        WaitingEffects.addRegenerationShields(gd, attacker.getId(), 1);
        Permanent abu = addCreatureReady(player2, new AbuJafar());
        attackAndBlock(attacker, abu);

        attacker.setMarkedDamage(2);
        harness.runStateBasedActions();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(attacker);
        assertThat(attacker.isAttacking()).isFalse();

        abu.setMarkedDamage(1);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Abu Ja'far");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(attacker);
    }

    @Test
    @DisplayName("Still destroys its blocker if it is returned to the battlefield in response to the trigger")
    void destroysBlockerWhenReturnedToBattlefieldInResponse() {
        Permanent abu = addCreatureReady(player1, new AbuJafar());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        attackAndBlock(abu, blocker);

        abu.setMarkedDamage(1);
        harness.runStateBasedActions();
        assertThat(gd.stack).hasSize(1);

        harness.castFromHand(player1, new ShallowGrave(), "{1}{B}");
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Abu Ja'far");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(blocker);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Abu Ja'far");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Destroys a blocker that regenerates as Abu Ja'far dies")
    void destroysBlockerThatRegeneratesAtTheSameTime() {
        Permanent abu = addCreatureReady(player1, new AbuJafar());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        WaitingEffects.addRegenerationShields(gd, blocker.getId(), 1);
        attackAndBlock(abu, blocker);

        abu.setMarkedDamage(1);
        blocker.setMarkedDamage(2);
        harness.runStateBasedActions();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(blocker);
        assertThat(blocker.isBlocking()).isFalse();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Destroys a blocker that regenerated out of combat with the trigger on the stack")
    void destroysBlockerThatLeavesCombatInResponse() {
        Permanent abu = addCreatureReady(player1, new AbuJafar());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        WaitingEffects.addRegenerationShields(gd, blocker.getId(), 1);
        attackAndBlock(abu, blocker);

        abu.setMarkedDamage(1);
        harness.runStateBasedActions();
        assertThat(gd.stack).hasSize(1);
        blocker.setMarkedDamage(2);
        harness.runStateBasedActions();
        assertThat(blocker.isBlocking()).isFalse();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    private void attackAndBlock(Permanent attacker, Permanent blocker) {
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        declareAttackersAndPrepareBlockers(player1, List.of(attackerIndex));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(blocker), attackerIndex)));
    }
}
