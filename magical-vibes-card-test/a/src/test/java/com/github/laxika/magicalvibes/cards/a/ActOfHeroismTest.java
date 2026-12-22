package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.h.HarrierNaga;
import com.github.laxika.magicalvibes.cards.m.Manalith;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ActOfHeroism.class, HarrierNaga.class, Manalith.class})
class ActOfHeroismTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving Act of Heroism untaps, boosts, and grants an additional block to target creature")
    void untapsBoostsAndGrantsAdditionalBlock() {
        Permanent target = addTappedCreature(player2);
        castActOfHeroism(target);

        assertThat(target.isTapped()).isFalse();
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(2);
        assertThat(gd.additionalBlocksThisTurn(target.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Boosted creature can block two attackers")
    void boostedCreatureCanBlockTwoAttackers() {
        Permanent blocker = addTappedCreature(player2);
        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        castActOfHeroism(blocker);

        addAttacker();
        addAttacker();

        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(blockerIdx, 0),
                new BlockerAssignment(blockerIdx, 1)
        ));

        assertThat(blocker.isBlocking()).isTrue();
        assertThat(blocker.getBlockingTargets()).containsExactlyInAnyOrder(0, 1);
    }

    @Test
    @DisplayName("Boosted creature still cannot block three attackers")
    void boostedCreatureCannotBlockThreeAttackers() {
        Permanent blocker = addTappedCreature(player2);
        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        castActOfHeroism(blocker);

        addAttacker();
        addAttacker();
        addAttacker();

        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(blockerIdx, 0),
                new BlockerAssignment(blockerIdx, 1),
                new BlockerAssignment(blockerIdx, 2)
        )))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("too many times");
    }

    @Test
    @DisplayName("Boost and additional-block grant wear off at end of turn")
    void effectsExpireAtEndOfTurn() {
        Permanent target = addTappedCreature(player2);
        castActOfHeroism(target);

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(gd.additionalBlocksThisTurn(target.getId())).isEqualTo(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
        assertThat(gd.additionalBlocksThisTurn(target.getId())).isZero();
    }

    @Test
    @DisplayName("Cannot target a non-creature permanent")
    void cannotTargetNonCreature() {
        addTappedCreature(player1); // a legal creature target must exist for the spell to be castable
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new Manalith());
        harness.setHand(player1, List.of(new ActOfHeroism()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, artifact.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("An already untapped creature still gets the boost and additional block")
    void alreadyUntappedCreatureGetsAllBenefits() {
        Permanent target = addCreatureReady(player1, new HarrierNaga());

        castActOfHeroism(target);

        assertThat(target.isTapped()).isFalse();
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(5);
        assertThat(gd.additionalBlocksThisTurn(target.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Two Acts of Heroism let the same creature block three attackers")
    void repeatedCastsStack() {
        Permanent blocker = addTappedCreature(player2);
        castActOfHeroism(blocker);
        castActOfHeroism(blocker);
        addAttacker();
        addAttacker();
        addAttacker();
        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(0, 1),
                new BlockerAssignment(0, 2)
        ));

        assertThat(gqs.getEffectivePower(gd, blocker)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, blocker)).isEqualTo(7);
        assertThat(blocker.getBlockingTargets()).containsExactlyInAnyOrder(0, 1, 2);
    }

    @Test
    @DisplayName("If its target leaves before resolution, no effects apply to another creature")
    void removedTargetDoesNotTransferEffects() {
        Permanent target = addTappedCreature(player2);
        Permanent other = addTappedCreature(player2);
        harness.setHand(player1, List.of(new ActOfHeroism()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castInstant(player1, 0, target.getId());
        gd.playerBattlefields.get(player2.getId()).remove(target);
        gd.playerGraveyards.get(player2.getId()).add(target.getCard());

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Act of Heroism");
        assertThat(other.isTapped()).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, other)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, other)).isZero();
        assertThat(gd.additionalBlocksThisTurn(other.getId())).isZero();
    }

    @Test
    @DisplayName("Untapping an attacking creature leaves it attacking")
    void untappedAttackerStaysInCombat() {
        Permanent attacker = addTappedCreature(player1);
        attacker.setAttacking(true);
        attacker.setAttackTarget(player2.getId());

        castActOfHeroism(attacker);

        assertThat(attacker.isTapped()).isFalse();
        assertThat(attacker.isAttacking()).isTrue();
        assertThat(attacker.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(5);
    }

    @Test
    @DisplayName("A creature that wasn't targeted still can't block two attackers")
    void untargetedCreatureKeepsNormalBlockingLimit() {
        Permanent target = addTappedCreature(player2);
        addCreatureReady(player2, new HarrierNaga());
        castActOfHeroism(target);
        addAttacker();
        addAttacker();
        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(1, 0),
                new BlockerAssignment(1, 1)
        )))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("too many times");
    }

    private void castActOfHeroism(Permanent target) {
        harness.setHand(player1, List.of(new ActOfHeroism()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    private Permanent addTappedCreature(Player player) {
        Permanent perm = addCreatureReady(player, new HarrierNaga());
        perm.tap();
        return perm;
    }

    private void addAttacker() {
        Permanent atk = addCreatureReady(player1, new HarrierNaga());
        atk.setAttacking(true);
    }
}
