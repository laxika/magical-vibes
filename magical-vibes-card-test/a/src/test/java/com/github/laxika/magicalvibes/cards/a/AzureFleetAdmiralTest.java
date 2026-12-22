package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SwordsToPlowshares;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AzureFleetAdmiral.class, GrizzlyBears.class, SwordsToPlowshares.class})
class AzureFleetAdmiralTest extends BaseCardTest {

    @Test
    @DisplayName("Its controller becomes the monarch when it enters")
    void becomesMonarchWhenItEnters() {
        harness.enterBattlefieldAndReturn(player1, new AzureFleetAdmiral());
        harness.passBothPriorities();

        assertThat(gd.monarchPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("It can't be blocked by a creature controlled by the monarch")
    void cannotBeBlockedByCreatureControlledByMonarch() {
        gd.monarchPlayerId = player2.getId();
        Permanent blocker = addCreatureReady(player2, new AzureFleetAdmiral());
        Permanent attacker = attackingAdmiral();

        prepareDeclareBlockers();

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(blockerIndex, attackerIndex))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("It can be blocked by a creature not controlled by the monarch")
    void canBeBlockedByCreatureNotControlledByMonarch() {
        gd.monarchPlayerId = player1.getId();
        Permanent blocker = addCreatureReady(player2, new AzureFleetAdmiral());
        Permanent attacker = attackingAdmiral();

        prepareDeclareBlockers();

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIndex, attackerIndex)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Entering takes the monarchy from the opponent when the trigger resolves")
    void takesExistingMonarchyOnResolution() {
        gd.monarchPlayerId = player2.getId();
        harness.enterBattlefieldAndReturn(player1, new AzureFleetAdmiral());

        assertThat(gd.monarchPlayerId).isEqualTo(player2.getId());
        harness.passBothPriorities();

        assertThat(gd.monarchPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Its controller still becomes the monarch if it's exiled in response to the trigger")
    void becomesMonarchAfterAdmiralLeaves() {
        Permanent admiral = harness.enterBattlefieldAndReturn(player1, new AzureFleetAdmiral());
        harness.setHand(player1, List.of(new SwordsToPlowshares()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castInstant(player1, 0, admiral.getId());
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Azure Fleet Admiral");
        assertThat(gd.monarchPlayerId).isNull();

        harness.passBothPriorities();

        assertThat(gd.monarchPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("The monarch's creature can still block another attacker")
    void restrictionAppliesOnlyToAdmiral() {
        gd.monarchPlayerId = player2.getId();
        Permanent blocker = addCreatureReady(player2, new AzureFleetAdmiral());
        attackingAdmiral();
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        otherAttacker.setAttacking(true);
        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(blocker),
                gd.playerBattlefields.get(player1.getId()).indexOf(otherAttacker))));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("It can be blocked when there is no monarch")
    void canBeBlockedWithoutMonarch() {
        gd.monarchPlayerId = null;
        Permanent blocker = addCreatureReady(player2, new AzureFleetAdmiral());
        Permanent attacker = attackingAdmiral();
        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(blocker),
                gd.playerBattlefields.get(player1.getId()).indexOf(attacker))));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Blocking uses the monarch at blocker declaration rather than at entry")
    void restrictionTracksMonarchChanges() {
        gd.monarchPlayerId = player2.getId();
        Permanent blocker = addCreatureReady(player2, new AzureFleetAdmiral());
        Permanent attacker = attackingAdmiral();

        harness.enterBattlefieldAndReturn(player1, new AzureFleetAdmiral());
        harness.passBothPriorities();
        assertThat(gd.monarchPlayerId).isEqualTo(player1.getId());
        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(blocker),
                gd.playerBattlefields.get(player1.getId()).indexOf(attacker))));

        assertThat(blocker.isBlocking()).isTrue();
    }

    private Permanent attackingAdmiral() {
        Permanent attacker = addCreatureReady(player1, new AzureFleetAdmiral());
        attacker.setAttacking(true);
        return attacker;
    }
}
