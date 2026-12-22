package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.MustAttackIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;

import com.github.laxika.magicalvibes.cards.g.GoldenBear;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.w.WildGriffin;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlluringScent.class, GoldenBear.class, Plains.class, WildGriffin.class})
class AlluringScentTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving sets the must-be-blocked-by-all flag on the target")
    void resolvingSetsFlag() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GoldenBear());
        castAlluringScent(target.getId());

        assertThat(gd.hasFloatingEffectOnPermanent(target.getId(), MustBeBlockedByAllCreaturesEffect.class)).isTrue();
    }

    @Test
    @DisplayName("Resolving sets only the by-all flag, not the weaker must-be-blocked-if-able one")
    void resolvingDoesNotSetTheIfAbleFlag() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GoldenBear());
        castAlluringScent(target.getId());

        assertThat(gd.hasFloatingEffectOnPermanent(target.getId(), MustBeBlockedIfAbleEffect.class)).isFalse();
        assertThat(gd.hasFloatingEffectOnPermanent(target.getId(), MustAttackIfAbleEffect.class)).isFalse();
        assertThat(gd.hasFloatingEffectOnPermanent(target.getId(), MustBlockEachCombatEffect.class)).isFalse();
    }

    @Test
    @DisplayName("Flag wears off at end of turn")
    void flagWearsOffAtEndOfTurn() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GoldenBear());
        castAlluringScent(target.getId());

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.hasFloatingEffectOnPermanent(target.getId(), MustBeBlockedByAllCreaturesEffect.class)).isFalse();
    }

    @Test
    @DisplayName("All able creatures must block the affected attacker")
    void allAbleCreaturesMustBlock() {
        Permanent attacker = addCreatureReady(player2, new GoldenBear());
        attacker.setAttacking(true);
        Permanent blocker1 = addCreatureReady(player1, new GoldenBear());
        Permanent blocker2 = addCreatureReady(player1, new GoldenBear());
        castAlluringScent(attacker.getId());

        prepareDeclareBlockers(player2);

        // Only one blocker assigned â€” illegal, both must block
        assertThatThrownBy(() -> gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must block");

        gs.declareBlockers(gd, player1, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)
        ));

        assertThat(blocker1.isBlocking()).isTrue();
        assertThat(blocker2.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Tapped creatures are not forced to block")
    void tappedCreaturesNotForcedToBlock() {
        Permanent attacker = addCreatureReady(player2, new GoldenBear());
        attacker.setAttacking(true);
        Permanent untapped = addCreatureReady(player1, new GoldenBear());
        Permanent tapped = addCreatureReady(player1, new GoldenBear());
        tapped.tap();
        castAlluringScent(attacker.getId());

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));

        assertThat(untapped.isBlocking()).isTrue();
        assertThat(tapped.isBlocking()).isFalse();
    }

    @Test
    @DisplayName("A creature unable to block the target is not forced to block")
    void unableCreatureIsNotForcedToBlock() {
        Permanent attacker = addCreatureReady(player2, new WildGriffin());
        attacker.setAttacking(true);
        Permanent blocker = addCreatureReady(player1, new GoldenBear());
        castAlluringScent(attacker.getId());

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of());

        assertThat(blocker.isBlocking()).isFalse();
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNonCreaturePermanent() {
        Permanent plains = harness.addToBattlefieldAndReturn(player2, new Plains());
        prepareAlluringScent();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, plains.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A blocker entering after resolution must still block")
    void blockerEnteringAfterResolutionMustBlock() {
        Permanent attacker = addCreatureReady(player2, new GoldenBear());
        castAlluringScent(attacker.getId());
        attacker.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(player1, new GoldenBear());

        prepareDeclareBlockers(player2);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player1, List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must block");
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("An affected nonattacking creature imposes no blocking requirement")
    void nonattackingTargetDoesNotForceBlocks() {
        Permanent target = addCreatureReady(player2, new GoldenBear());
        Permanent attacker = addCreatureReady(player2, new GoldenBear());
        Permanent blocker = addCreatureReady(player1, new GoldenBear());
        castAlluringScent(target.getId());
        attacker.setAttacking(true);

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of());

        assertThat(blocker.isBlocking()).isFalse();
    }

    @Test
    @DisplayName("Blockers may split between two affected attackers")
    void blockersMaySplitBetweenAffectedAttackers() {
        Permanent attacker1 = addCreatureReady(player2, new GoldenBear());
        Permanent attacker2 = addCreatureReady(player2, new GoldenBear());
        Permanent blocker1 = addCreatureReady(player1, new GoldenBear());
        Permanent blocker2 = addCreatureReady(player1, new GoldenBear());
        castAlluringScent(attacker1.getId());
        castAlluringScent(attacker2.getId());
        attacker1.setAttacking(true);
        attacker2.setAttacking(true);

        prepareDeclareBlockers(player2);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must block");
        gs.declareBlockers(gd, player1, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 1)
        ));

        assertThat(blocker1.isBlocking()).isTrue();
        assertThat(blocker2.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("A creature able to block the target can't block another attacker instead")
    void cannotBlockAnotherAttackerInstead() {
        Permanent affected = addCreatureReady(player2, new GoldenBear());
        Permanent other = addCreatureReady(player2, new GoldenBear());
        Permanent blocker = addCreatureReady(player1, new GoldenBear());
        castAlluringScent(affected.getId());
        affected.setAttacking(true);
        other.setAttacking(true);

        prepareDeclareBlockers(player2);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 1))))
                .isInstanceOf(IllegalStateException.class);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    private void castAlluringScent(UUID targetId) {
        prepareAlluringScent();
        harness.castAndResolveSorcery(player1, 0, targetId);
    }

    private void prepareAlluringScent() {
        harness.setHand(player1, List.of(new AlluringScent()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }
}
