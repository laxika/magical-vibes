package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.e.ElvishAberration;
import com.github.laxika.magicalvibes.cards.s.Stabilizer;
import com.github.laxika.magicalvibes.cards.t.TreetopScout;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AcceleratedMutation.class, ElvishAberration.class, Stabilizer.class, TreetopScout.class})
class AcceleratedMutationTest extends BaseCardTest {

    @Test
    void givesTargetCreaturePlusGreatestManaValueAmongYourPermanents() {
        harness.addToBattlefield(player1, new ElvishAberration());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new TreetopScout());
        harness.setHand(player1, List.of(new AcceleratedMutation()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castAndResolveInstant(player1, 0, target.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(6);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(6);
    }

    @Test
    @DisplayName("Uses only the greatest mana value, not the total, and counts the target if you control it")
    void usesGreatestManaValueRatherThanTotal() {
        harness.addToBattlefield(player1, new Stabilizer());
        harness.addToBattlefield(player1, new TreetopScout());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new ElvishAberration());
        harness.setHand(player1, List.of(new AcceleratedMutation()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castAndResolveInstant(player1, 0, target.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(6);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(6);
    }

    @Test
    void evaluatesGreatestManaValueAtResolution() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new TreetopScout());
        Permanent elvishAberration = harness.addToBattlefieldAndReturn(player1, new ElvishAberration());
        harness.setHand(player1, List.of(new AcceleratedMutation()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castInstant(player1, 0, target.getId());
        gd.playerBattlefields.get(player1.getId()).remove(elvishAberration);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(1);
    }

    @Test
    void countsNonCreaturePermanentsYouControl() {
        harness.addToBattlefield(player1, new Stabilizer());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new TreetopScout());
        harness.setHand(player1, List.of(new AcceleratedMutation()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castAndResolveInstant(player1, 0, target.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(2);
    }

    @Test
    void ignoresHigherManaValuePermanentsControlledByOpponent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new TreetopScout());
        harness.addToBattlefield(player2, new ElvishAberration());
        harness.setHand(player1, List.of(new AcceleratedMutation()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castAndResolveInstant(player1, 0, target.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    void boostWearsOffAtCleanupStep() {
        harness.addToBattlefield(player1, new ElvishAberration());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new TreetopScout());
        harness.setHand(player1, List.of(new AcceleratedMutation()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    void cannotTargetNonCreaturePermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Stabilizer());
        harness.setHand(player1, List.of(new AcceleratedMutation()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    void givesNoBoostWhenTheControllerHasNoPermanents() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new TreetopScout());
        harness.setHand(player1, List.of(new AcceleratedMutation()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castAndResolveInstant(player1, 0, target.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    void ignoresPrintedManaValueOfFaceDownPermanents() {
        Permanent faceDown = harness.addToBattlefieldAndReturn(player1, new ElvishAberration());
        faceDown.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.addToBattlefield(player1, new Stabilizer());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new TreetopScout());
        harness.setHand(player1, List.of(new AcceleratedMutation()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castAndResolveInstant(player1, 0, target.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(2);
    }

    @Test
    void boostRemainsFixedAfterGreatestManaValuePermanentLeaves() {
        Permanent elvishAberration = harness.addToBattlefieldAndReturn(player1, new ElvishAberration());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new TreetopScout());
        harness.setHand(player1, List.of(new AcceleratedMutation()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castAndResolveInstant(player1, 0, target.getId());
        gd.playerBattlefields.get(player1.getId()).remove(elvishAberration);
        harness.runStateBasedActions();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(7);
    }

    @Test
    void doesNotBoostTargetThatLeavesBeforeResolution() {
        harness.addToBattlefield(player1, new ElvishAberration());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new TreetopScout());
        harness.setHand(player1, List.of(new AcceleratedMutation()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castInstant(player1, 0, target.getId());
        gd.playerBattlefields.get(player2.getId()).remove(target);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Accelerated Mutation");
    }
}
