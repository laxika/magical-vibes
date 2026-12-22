package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.EvilPresence;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.Frogify;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.NaturalAffinity;
import com.github.laxika.magicalvibes.cards.s.SeasClaim;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Anaconda.class, EvilPresence.class, Forest.class, Frogify.class, GrizzlyBears.class,
        NaturalAffinity.class, SeasClaim.class, Swamp.class})
class AnacondaTest extends BaseCardTest {

    @Test
    @DisplayName("Anaconda cannot be blocked when Evil Presence turned the defending player's Forest into a Swamp")
    void cannotBeBlockedWhenForestBecameSwamp() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.addToBattlefieldAndReturn(player1, new EvilPresence()).setAttachedTo(forest.getId());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player1, new Anaconda());

        assertThatThrownBy(() -> attackAndBlock(attacker, blocker))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked");
    }

    @Test
    @DisplayName("Anaconda can be blocked when Sea's Claim turned the defending player's only Swamp into an Island")
    void canBeBlockedWhenSwampBecameIsland() {
        Permanent swamp = harness.addToBattlefieldAndReturn(player2, new Swamp());
        harness.addToBattlefieldAndReturn(player1, new SeasClaim()).setAttachedTo(swamp.getId());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player1, new Anaconda());

        attackAndBlock(attacker, blocker);

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Anaconda can be blocked when the defending player's only Swamp has lost the land card type")
    void canBeBlockedWhenSwampIsNoLongerLand() {
        Permanent swamp = harness.addToBattlefieldAndReturn(player2, new Swamp());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player1, new Anaconda());
        harness.castFromHand(player1, new NaturalAffinity(), "{2}{G}");
        harness.passBothPriorities();
        harness.addToBattlefieldAndReturn(player1, new Frogify()).setAttachedTo(swamp.getId());
        assertThat(gqs.isCreature(gd, swamp)).isTrue();
        assertThat(gqs.isLand(gd, swamp)).isFalse();

        attackAndBlock(attacker, blocker);

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Anaconda can be blocked when the defending player's only Swamp card is a face-down creature")
    void canBeBlockedWhenSwampIsFaceDown() {
        faceDown(player2, new Swamp());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player1, new Anaconda());

        attackAndBlock(attacker, blocker);

        assertThat(blocker.isBlocking()).isTrue();
    }

    private void attackAndBlock(Permanent attacker, Permanent blocker) {
        int attackerIdx = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        declareAttackersAndPrepareBlockers(List.of(attackerIdx));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIdx, attackerIdx)));
    }

    @Test
    @DisplayName("Anaconda deals combat damage through swampwalk despite an available blocker")
    void dealsCombatDamageThroughSwampwalk() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player2, new Swamp());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player1, new Anaconda());

        declareAttackersAndPrepareBlockers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));
        gs.declareBlockers(gd, player2, List.of());
        resolveCombat();

        harness.assertLife(player2, 17);
        assertThat(blocker.isBlocking()).isFalse();
        harness.assertOnBattlefield(player1, "Anaconda");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Anaconda cannot be blocked when defending player controls a Swamp")
    void cannotBeBlockedWhenDefenderControlsSwamp() {
        harness.addToBattlefield(player2, new Swamp());

        Permanent blockerPerm = addCreatureReady(player2, new GrizzlyBears());
        Permanent atkPerm = addCreatureReady(player1, new Anaconda());
        declareAttackersAndPrepareBlockers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(atkPerm)));

        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blockerPerm);
        int attackerIdx = gd.playerBattlefields.get(player1.getId()).indexOf(atkPerm);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIdx, attackerIdx))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked");
    }

    @Test
    @DisplayName("Anaconda can be blocked when defending player does not control a Swamp")
    void canBeBlockedWhenDefenderDoesNotControlSwamp() {
        Permanent blockerPerm = addCreatureReady(player2, new GrizzlyBears());
        Permanent atkPerm = addCreatureReady(player1, new Anaconda());
        declareAttackersAndPrepareBlockers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(atkPerm)));

        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blockerPerm);
        int attackerIdx = gd.playerBattlefields.get(player1.getId()).indexOf(atkPerm);

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIdx, attackerIdx)));

        assertThat(blockerPerm.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Anaconda can be blocked when only the attacking player controls a Swamp")
    void canBeBlockedWhenOnlyAttackerControlsSwamp() {
        harness.addToBattlefield(player1, new Swamp());

        Permanent blockerPerm = addCreatureReady(player2, new GrizzlyBears());
        Permanent atkPerm = addCreatureReady(player1, new Anaconda());
        declareAttackersAndPrepareBlockers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(atkPerm)));

        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blockerPerm);
        int attackerIdx = gd.playerBattlefields.get(player1.getId()).indexOf(atkPerm);

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIdx, attackerIdx)));

        assertThat(blockerPerm.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Anaconda can be blocked when defending player controls a non-Swamp land")
    void canBeBlockedWhenDefenderControlsNonSwampLand() {
        harness.addToBattlefield(player2, new Forest());

        Permanent blockerPerm = addCreatureReady(player2, new GrizzlyBears());
        Permanent atkPerm = addCreatureReady(player1, new Anaconda());
        declareAttackersAndPrepareBlockers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(atkPerm)));

        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blockerPerm);
        int attackerIdx = gd.playerBattlefields.get(player1.getId()).indexOf(atkPerm);

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIdx, attackerIdx)));

        assertThat(blockerPerm.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Anaconda cannot be blocked when defending player controls a tapped Swamp")
    void cannotBeBlockedWhenDefenderControlsTappedSwamp() {
        harness.addToBattlefieldAndReturn(player2, new Swamp()).tap();

        Permanent blockerPerm = addCreatureReady(player2, new GrizzlyBears());
        Permanent atkPerm = addCreatureReady(player1, new Anaconda());
        declareAttackersAndPrepareBlockers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(atkPerm)));

        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blockerPerm);
        int attackerIdx = gd.playerBattlefields.get(player1.getId()).indexOf(atkPerm);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIdx, attackerIdx))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked");
    }
}
