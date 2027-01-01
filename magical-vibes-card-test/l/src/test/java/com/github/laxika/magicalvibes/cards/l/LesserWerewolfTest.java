package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.r.RagingBull;
import com.github.laxika.magicalvibes.model.CounterType;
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

@CardUsed({LesserWerewolf.class, RagingBull.class})
class LesserWerewolfTest extends BaseCardTest {

    @Test
    @DisplayName("Gets -1/-0 and puts a -0/-1 counter on a creature blocking it")
    void weakensSelfAndCountersBlocker() {
        Permanent werewolf = addCreatureReady(player1, new LesserWerewolf());
        Permanent blocker = addCreatureReady(player2, new RagingBull());

        declareAttackersAndPrepareBlockers(List.of(battlefieldIndex(player1, werewolf)));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                battlefieldIndex(player2, blocker), battlefieldIndex(player1, werewolf))));

        activate(werewolf, blocker);

        assertThat(gqs.getEffectivePower(gd, werewolf)).isEqualTo(1);
        assertThat(blocker.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, blocker)).isEqualTo(1);
    }

    @Test
    @DisplayName("Checks the power condition once before applying both effects")
    void stillCountersTargetWhenThePowerBecomesZero() {
        Permanent werewolf = addCreatureReady(player1, new LesserWerewolf());
        PermanentGrants.setPowerBoost(gd, werewolf, -1);
        Permanent blocker = addCreatureReady(player2, new RagingBull());

        declareAttackersAndPrepareBlockers(List.of(battlefieldIndex(player1, werewolf)));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                battlefieldIndex(player2, blocker), battlefieldIndex(player1, werewolf))));

        activate(werewolf, blocker);

        assertThat(gqs.getEffectivePower(gd, werewolf)).isZero();
        assertThat(blocker.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Does nothing when its power is zero")
    void doesNothingAtZeroPower() {
        Permanent werewolf = addCreatureReady(player1, new LesserWerewolf());
        PermanentGrants.setPowerBoost(gd, werewolf, -2);
        Permanent blocker = addCreatureReady(player2, new RagingBull());

        declareAttackersAndPrepareBlockers(List.of(battlefieldIndex(player1, werewolf)));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                battlefieldIndex(player2, blocker), battlefieldIndex(player1, werewolf))));

        activate(werewolf, blocker);

        assertThat(gqs.getEffectivePower(gd, werewolf)).isZero();
        assertThat(blocker.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Can target an attacker when this creature blocks it")
    void weakensSelfAndCountersAttackerWhenBlocking() {
        Permanent werewolf = addCreatureReady(player1, new LesserWerewolf());
        Permanent attacker = addCreatureReady(player2, new RagingBull());

        declareAttackersAndPrepareBlockers(player2, List.of(battlefieldIndex(player2, attacker)));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(
                battlefieldIndex(player1, werewolf), battlefieldIndex(player2, attacker))));

        activate(werewolf, attacker);

        assertThat(gqs.getEffectivePower(gd, werewolf)).isEqualTo(1);
        assertThat(attacker.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target a creature not blocking or blocked by it")
    void cannotTargetUnrelatedCreature() {
        Permanent werewolf = addCreatureReady(player1, new LesserWerewolf());
        Permanent unrelated = addCreatureReady(player2, new RagingBull());

        prepareDeclareBlockers(player1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(
                player1, battlefieldIndex(player1, werewolf), null, unrelated.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can activate only during the declare blockers step")
    void cannotActivateOutsideDeclareBlockers() {
        Permanent werewolf = addCreatureReady(player1, new LesserWerewolf());
        Permanent blocker = addCreatureReady(player2, new RagingBull());

        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(
                player1, battlefieldIndex(player1, werewolf), null, blocker.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("declare blockers");
    }

    @Test
    @DisplayName("Stacked activations check power separately as each resolves")
    void stackedActivationsStopApplyingAtZeroPower() {
        Permanent werewolf = addCreatureReady(player1, new LesserWerewolf());
        Permanent blocker = addCreatureReady(player2, new LesserWerewolf());

        declareAttackersAndPrepareBlockers(List.of(battlefieldIndex(player1, werewolf)));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                battlefieldIndex(player2, blocker), battlefieldIndex(player1, werewolf))));

        harness.addMana(player1, ManaColor.BLACK, 3);
        for (int i = 0; i < 3; i++) {
            harness.activateAbility(player1, battlefieldIndex(player1, werewolf), null, blocker.getId());
        }
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, werewolf)).isZero();
        assertThat(blocker.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, blocker)).isEqualTo(2);
    }

    @Test
    @DisplayName("An ability with a departed target does not reduce the source's power")
    void doesNotWeakenSelfWhenTargetLeavesBeforeResolution() {
        Permanent werewolf = addCreatureReady(player1, new LesserWerewolf());
        Permanent blocker = addCreatureReady(player2, new RagingBull());

        declareAttackersAndPrepareBlockers(List.of(battlefieldIndex(player1, werewolf)));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                battlefieldIndex(player2, blocker), battlefieldIndex(player1, werewolf))));

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, battlefieldIndex(player1, werewolf), null, blocker.getId());
        gd.playerBattlefields.get(player2.getId()).remove(blocker);
        gd.playerGraveyards.get(player2.getId()).add(blocker.getCard());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, werewolf)).isEqualTo(2);
        assertThat(blocker.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isZero();
    }

    private void activate(Permanent werewolf, Permanent target) {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, battlefieldIndex(player1, werewolf), null, target.getId());
        harness.passBothPriorities();
    }
}
