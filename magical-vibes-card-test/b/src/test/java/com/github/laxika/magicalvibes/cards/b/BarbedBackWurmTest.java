package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.i.Incinerate;
import com.github.laxika.magicalvibes.cards.i.IronTuskElephant;
import com.github.laxika.magicalvibes.cards.w.WildElephant;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarbedBackWurm.class, Incinerate.class, IronTuskElephant.class, WildElephant.class})
class BarbedBackWurmTest extends BaseCardTest {

    @Test
    @DisplayName("Green blocker gets -1/-1")
    void greenBlockerGetsMinusOneMinusOne() {
        addCreatureReady(player1, new BarbedBackWurm());
        Permanent blocker = addCreatureReady(player2, new WildElephant());

        blockWurmWith(0);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, null, blocker.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, blocker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, blocker)).isEqualTo(2);
    }

    @Test
    @DisplayName("The -1/-1 wears off at end of turn")
    void boostWearsOffAtEndOfTurn() {
        addCreatureReady(player1, new BarbedBackWurm());
        Permanent blocker = addCreatureReady(player2, new WildElephant());

        blockWurmWith(0);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, null, blocker.getId());
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, blocker)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, blocker)).isEqualTo(3);
    }

    @Test
    @DisplayName("A non-green blocker is an illegal target")
    void nonGreenBlockerCannotBeTargeted() {
        addCreatureReady(player1, new BarbedBackWurm());
        Permanent blocker = addCreatureReady(player2, new IronTuskElephant());

        blockWurmWith(0);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, blocker.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A green creature that isn't blocking the Wurm is an illegal target")
    void nonBlockingGreenCreatureCannotBeTargeted() {
        addCreatureReady(player1, new BarbedBackWurm());
        addCreatureReady(player2, new WildElephant());
        Permanent bystander = addCreatureReady(player2, new WildElephant());

        blockWurmWith(0);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, bystander.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A green creature blocking another attacker is an illegal target")
    void blockerOfAnotherAttackerCannotBeTargeted() {
        addCreatureReady(player1, new BarbedBackWurm());
        addCreatureReady(player1, new BarbedBackWurm());
        Permanent blocker = addCreatureReady(player2, new WildElephant());

        declareAttackersAndPrepareBlockers(List.of(0, 1));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        resolveAllTriggers();
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, blocker.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Black mana is required to activate the ability")
    void blackManaIsRequired() {
        addCreatureReady(player1, new BarbedBackWurm());
        Permanent blocker = addCreatureReady(player2, new WildElephant());

        blockWurmWith(0);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, blocker.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Repeated activations stack without tapping the attacking Wurm")
    void repeatedActivationsStack() {
        Permanent wurm = addCreatureReady(player1, new BarbedBackWurm());
        Permanent blocker = addCreatureReady(player2, new WildElephant());

        blockWurmWith(0);
        assertThat(wurm.isTapped()).isTrue();
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.activateAbility(player1, 0, null, blocker.getId());
        harness.activateAbility(player1, 0, null, blocker.getId());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, blocker)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, blocker)).isEqualTo(1);
        harness.assertOnBattlefield(player2, "Wild Elephant");
    }

    @Test
    @DisplayName("Repeated activations put a blocker with zero toughness into the graveyard")
    void repeatedActivationsKillBlocker() {
        addCreatureReady(player1, new BarbedBackWurm());
        Permanent blocker = addCreatureReady(player2, new WildElephant());

        blockWurmWith(0);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.activateAbility(player1, 0, null, blocker.getId());
        harness.activateAbility(player1, 0, null, blocker.getId());
        harness.activateAbility(player1, 0, null, blocker.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Wild Elephant");
        harness.assertInGraveyard(player2, "Wild Elephant");
        harness.assertOnBattlefield(player1, "Barbed-Back Wurm");
    }

    @Test
    @DisplayName("A creature that stops blocking before resolution is no longer a legal target")
    void targetMustStillBeBlockingAtResolution() {
        addCreatureReady(player1, new BarbedBackWurm());
        Permanent blocker = addCreatureReady(player2, new WildElephant());

        blockWurmWith(0);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, null, blocker.getId());
        blocker.setBlocking(false);
        blocker.getBlockingTargetIds().clear();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, blocker)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, blocker)).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The ability still shrinks the blocker if the Wurm dies in response")
    void resolvesAfterWurmDiesInResponse() {
        Permanent wurm = addCreatureReady(player1, new BarbedBackWurm());
        Permanent blocker = addCreatureReady(player2, new WildElephant());

        blockWurmWith(0);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, null, blocker.getId());
        harness.setHand(player2, List.of(new Incinerate()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.castAndResolveInstant(player2, 0, wurm.getId());

        harness.assertInGraveyard(player1, "Barbed-Back Wurm");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, blocker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, blocker)).isEqualTo(2);
    }

    @Test
    @DisplayName("Only the targeted creature is affected when two green creatures block the Wurm")
    void onlyTargetedBlockerIsAffected() {
        addCreatureReady(player1, new BarbedBackWurm());
        Permanent untargeted = addCreatureReady(player2, new WildElephant());
        Permanent targeted = addCreatureReady(player2, new WildElephant());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));
        resolveAllTriggers();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, null, targeted.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, targeted)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, targeted)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, untargeted)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, untargeted)).isEqualTo(3);
    }

    /** Attacks with the Wurm and blocks it with player2's creature at {@code blockerIndex}. */
    private void blockWurmWith(int blockerIndex) {
        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIndex, 0)));
        resolveAllTriggers();
    }
}
