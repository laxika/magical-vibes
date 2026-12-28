package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.cards.g.GlorySeeker;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ButcherOrgg.class, GlorySeeker.class})
class ButcherOrggTest extends BaseCardTest {

    @Test
    @DisplayName("Butcher Orgg can divide its combat damage among defending creatures and player")
    void dividesBlockedCombatDamageAmongDefendingCreaturesAndPlayer() {
        harness.setLife(player2, 20);
        Permanent orgg = addCreatureReady(player1, new ButcherOrgg());
        Permanent blocker = addCreatureReady(player2, new GlorySeeker());
        Permanent otherCreature = addCreatureReady(player2, new GlorySeeker());
        orgg.setAttacking(true);
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);

        resolveCombat();

        PendingInteraction.CombatDamageAssignment prompt =
                gd.interaction.activeInteraction(PendingInteraction.CombatDamageAssignment.class);
        assertThat(prompt).isNotNull();
        assertThat(prompt.validTargets()).extracting(target -> target.id())
                .contains(blocker.getId(), otherCreature.getId(), player2.getId());

        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                blocker.getId(), 2,
                otherCreature.getId(), 2,
                player2.getId(), 2));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(blocker.getId())
                        || permanent.getId().equals(otherCreature.getId()));
    }

    @Test
    @DisplayName("Butcher Orgg can divide unblocked combat damage among defending creatures and player")
    void dividesUnblockedCombatDamageAmongDefendingCreatureAndPlayer() {
        harness.setLife(player2, 20);
        Permanent orgg = addCreatureReady(player1, new ButcherOrgg());
        Permanent defendingCreature = addCreatureReady(player2, new GlorySeeker());
        orgg.setAttacking(true);

        resolveCombat();

        assertThatThrownBy(() -> harness.handleCombatDamageAssigned(
                player1, 0, Map.of(orgg.getId(), 6)))
                .isInstanceOf(IllegalStateException.class);

        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                defendingCreature.getId(), 1,
                player2.getId(), 5));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(15);
        assertThat(defendingCreature.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Butcher Orgg does not prompt when the defending player controls no creatures")
    void doesNotPromptWithoutDefendingCreatures() {
        harness.setLife(player2, 20);
        Permanent orgg = addCreatureReady(player1, new ButcherOrgg());
        orgg.setAttacking(true);

        resolveCombat();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
    }

    @Test
    @DisplayName("A blocking Butcher Orgg can divide its combat damage among its defending player and creatures")
    void blockingOrggCanDivideDamageAmongItsDefendingPlayerAndCreatures() {
        harness.setLife(player2, 20);
        Permanent attacker = addCreatureReady(player1, new GlorySeeker());
        attacker.setAttacking(true);
        Permanent orgg = addCreatureReady(player2, new ButcherOrgg());
        Permanent ownCreature = addCreatureReady(player2, new GlorySeeker());
        orgg.setBlocking(true);
        blockAttackerAt(orgg, 0);

        resolveCombat();

        PendingInteraction.CombatDamageAssignment prompt =
                gd.interaction.activeInteraction(PendingInteraction.CombatDamageAssignment.class);
        assertThat(prompt).isNotNull();
        assertThat(prompt.playerId()).isEqualTo(player2.getId());
        assertThat(prompt.validTargets()).extracting(target -> target.id())
                .contains(attacker.getId(), ownCreature.getId(), player2.getId());

        harness.handleCombatDamageAssigned(player2, 0, Map.of(
                ownCreature.getId(), 2,
                player2.getId(), 4));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
        assertThat(ownCreature.getMarkedDamage()).isEqualTo(2);
        assertThat(orgg.getMarkedDamage()).isEqualTo(2);
        assertThat(attacker.getMarkedDamage()).isZero();
        assertThat(DamageHistory.damage(gd.turnHistory(),
                DamageHistory.combat().and(DamageHistory.toAnyPlayer())).map(damage -> damage.source().controllerId()))
                .contains(player2.getId()).doesNotContain(player1.getId());
    }

    @Test
    @DisplayName("A blocking Butcher Orgg may assign normally but cannot mix normal and alternative assignments")
    void blockingOrggCanChooseNormalAssignmentAfterRejectingMixedAssignment() {
        Permanent attacker = addCreatureReady(player1, new GlorySeeker());
        attacker.setAttacking(true);
        Permanent orgg = addCreatureReady(player2, new ButcherOrgg());
        orgg.setBlocking(true);
        blockAttackerAt(orgg, 0);
        resolveCombat();

        assertThatThrownBy(() -> harness.handleCombatDamageAssigned(player2, 0,
                Map.of(attacker.getId(), 2, player2.getId(), 4)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleCombatDamageAssigned(player2, 0,
                Map.of(attacker.getId(), 7, player2.getId(), -1)))
                .isInstanceOf(IllegalStateException.class);

        harness.handleCombatDamageAssigned(player2, 0, Map.of(attacker.getId(), 6));

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(attacker);
        assertThat(orgg.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Butcher Orgg rejects negative combat damage assignments")
    void rejectsNegativeCombatDamageAssignment() {
        harness.setLife(player2, 20);
        Permanent orgg = addCreatureReady(player1, new ButcherOrgg());
        Permanent blocker = addCreatureReady(player2, new GlorySeeker());
        orgg.setAttacking(true);
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);

        resolveCombat();

        assertThatThrownBy(() -> harness.handleCombatDamageAssigned(
                player1, 0, Map.of(blocker.getId(), 7, player2.getId(), -1)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A blocked Butcher Orgg can assign all damage to the defending player")
    void assignsAllBlockedDamageToDefendingPlayer() {
        harness.setLife(player2, 20);
        Permanent orgg = addCreatureReady(player1, new ButcherOrgg());
        Permanent blocker = addCreatureReady(player2, new GlorySeeker());
        orgg.setAttacking(true);
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);

        resolveCombat();
        harness.handleCombatDamageAssigned(player1, 0, Map.of(player2.getId(), 6));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
        assertThat(blocker.getMarkedDamage()).isZero();
        assertThat(orgg.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(blocker);
    }

    @Test
    @DisplayName("A blocked Butcher Orgg can assign all damage to a creature that is not blocking")
    void assignsAllBlockedDamageToNonblockingCreature() {
        harness.setLife(player2, 20);
        Permanent orgg = addCreatureReady(player1, new ButcherOrgg());
        Permanent blocker = addCreatureReady(player2, new GlorySeeker());
        Permanent otherCreature = addCreatureReady(player2, new GlorySeeker());
        orgg.setAttacking(true);
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);

        resolveCombat();
        harness.handleCombatDamageAssigned(player1, 0, Map.of(otherCreature.getId(), 6));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(blocker.getMarkedDamage()).isZero();
        assertThat(orgg.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .contains(blocker).doesNotContain(otherCreature);
    }

    @Test
    @DisplayName("A blocked Butcher Orgg with no blockers remaining assigns no damage")
    void assignsNoDamageWhenAllBlockersHaveLeftCombat() {
        harness.setLife(player2, 20);
        Permanent orgg = addCreatureReady(player1, new ButcherOrgg());
        Permanent defendingCreature = addCreatureReady(player2, new GlorySeeker());
        orgg.setAttacking(true);
        orgg.setBlockedWithoutBlockers(true);

        resolveCombat();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(defendingCreature.getMarkedDamage()).isZero();
    }
}
