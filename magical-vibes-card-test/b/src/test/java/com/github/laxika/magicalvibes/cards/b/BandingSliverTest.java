package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MetallicSliver;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BandingSliver.class, BonescytheSliver.class, GrizzlyBears.class, MetallicSliver.class})
class BandingSliverTest extends BaseCardTest {

    @Test
    @DisplayName("Banding Sliver grants banding to itself")
    void grantsBandingToSelf() {
        Permanent sliver = addCreatureReady(player1, new BandingSliver());

        assertThat(gqs.hasKeyword(gd, sliver, Keyword.BANDING)).isTrue();
    }

    @Test
    @DisplayName("Grants banding to another Sliver you control")
    void grantsBandingToOtherSliver() {
        Permanent otherSliver = addCreatureReady(player1, new BonescytheSliver());
        addCreatureReady(player1, new BandingSliver());

        assertThat(gqs.hasKeyword(gd, otherSliver, Keyword.BANDING)).isTrue();
    }

    @Test
    @DisplayName("Does not grant banding to a non-Sliver creature")
    void doesNotGrantToNonSliver() {
        addCreatureReady(player1, new BandingSliver());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, bears, Keyword.BANDING)).isFalse();
    }

    @Test
    @DisplayName("Grants banding to an opponent's Sliver")
    void grantsBandingToOpponentSliver() {
        addCreatureReady(player1, new BandingSliver());
        Permanent opponentSliver = addCreatureReady(player2, new BonescytheSliver());

        assertThat(gqs.hasKeyword(gd, opponentSliver, Keyword.BANDING)).isTrue();
    }

    @Test
    @DisplayName("Does not grant banding to an opposing non-Sliver")
    void doesNotGrantToOpposingNonSliver() {
        addCreatureReady(player1, new BandingSliver());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, bears, Keyword.BANDING)).isFalse();
    }

    @Test
    @DisplayName("Slivers lose granted banding when the source leaves the battlefield")
    void losesBandingWhenSourceLeaves() {
        Permanent source = addCreatureReady(player1, new BandingSliver());
        Permanent otherSliver = addCreatureReady(player1, new BonescytheSliver());
        assertThat(gqs.hasKeyword(gd, otherSliver, Keyword.BANDING)).isTrue();

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, source));

        assertThat(gqs.hasKeyword(gd, otherSliver, Keyword.BANDING)).isFalse();
    }

    @Test
    @DisplayName("Slivers with granted banding can attack in a band with one non-Sliver, and the band outlasts the grant")
    void grantedBandingFormsLastingBand() {
        Permanent firstSliver = addCreatureReady(player1, new MetallicSliver());
        Permanent secondSliver = addCreatureReady(player1, new MetallicSliver());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent source = addCreatureReady(player1, new BandingSliver());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());

        declareBand(List.of(0, 1, 2), List.of(List.of(0, 1, 2)));
        assertThat(firstSliver.getBandId()).isNotNull();
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, source));

        assertThat(gqs.hasKeyword(gd, firstSliver, Keyword.BANDING)).isFalse();
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 2)));

        assertThat(blocker.getBlockingTargetIds())
                .contains(firstSliver.getId(), secondSliver.getId(), bears.getId());
    }

    @Test
    @DisplayName("A Sliver can't attack in a band with two non-Slivers")
    void cannotBandWithTwoNonSlivers() {
        addCreatureReady(player1, new BandingSliver());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        assertThatThrownBy(() -> declareBand(List.of(0, 1, 2), List.of(List.of(0, 1, 2))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at most one creature without banding");
    }

    @Test
    @DisplayName("An opponent's blocking Slivers let that opponent divide the attacker's combat damage")
    void opponentsBlockingSliversDivideAttackerDamage() {
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new BandingSliver());
        Permanent firstBlocker = addCreatureReady(player2, new MetallicSliver());
        Permanent secondBlocker = addCreatureReady(player2, new MetallicSliver());

        blockFirstAttackerWithTwoCreatures();
        harness.passBothPriorities();

        assertDamageAssigner(player2);
        harness.handleCombatDamageAssigned(player2, 0, Map.of(secondBlocker.getId(), 2));

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(firstBlocker);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(secondBlocker);
    }

    @Test
    @DisplayName("The attacking player divides the damage if blocking Slivers lose banding before combat damage")
    void attackingPlayerDividesDamageAfterBandingIsLost() {
        addCreatureReady(player1, new GrizzlyBears());
        Permanent source = addCreatureReady(player1, new BandingSliver());
        addCreatureReady(player2, new MetallicSliver());
        addCreatureReady(player2, new MetallicSliver());

        blockFirstAttackerWithTwoCreatures();
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, source));
        harness.passBothPriorities();

        assertDamageAssigner(player1);
    }

    private void blockFirstAttackerWithTwoCreatures() {
        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)));
    }

    private void assertDamageAssigner(Player player) {
        PendingInteraction.CombatDamageAssignment prompt =
                gd.interaction.activeInteraction(PendingInteraction.CombatDamageAssignment.class);
        assertThat(prompt).isNotNull();
        assertThat(prompt.playerId()).isEqualTo(player.getId());
        assertThat(prompt.totalDamage()).isEqualTo(2);
    }

    private void declareBand(List<Integer> attackerIndices, List<List<Integer>> bands) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        harness.inMutationScope(() -> harness.getCombatAttackService()
                .declareAttackers(gd, player1, attackerIndices, null, bands));
    }
}
