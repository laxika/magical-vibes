package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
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

@CardUsed({AtomicMicrosizer.class, GrizzlyBears.class})
class AtomicMicrosizerTest extends BaseCardTest {

    @Test
    @DisplayName("Equipped creature gets +1/+0")
    void equippedCreatureGetsBoost() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent microsizer = addMicrosizerReady();
        microsizer.setAttachedTo(creature.getId());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Attacking lets the controller make a target creature 1/1 and unblockable")
    void attackTriggerMakesTargetOneOneAndUnblockable() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent microsizer = addMicrosizerReady();
        microsizer.setAttachedTo(attacker.getId());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(1);
        assertThat(gqs.hasCantBeBlocked(gd, target)).isTrue();
    }

    @Test
    @DisplayName("The attack trigger can be declined and its effects expire at end of turn")
    void attackTriggerCanBeDeclinedAndExpires() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent microsizer = addMicrosizerReady();
        microsizer.setAttachedTo(attacker.getId());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
        assertThat(gqs.hasCantBeBlocked(gd, target)).isFalse();

        declareEndStep();
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
    }

    @Test
    @DisplayName("Equip attaches to a controlled creature for two mana")
    void equipAttachesAndBoostsCreature() {
        Permanent microsizer = addMicrosizerReady();
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, creature.getId());
        harness.passBothPriorities();

        assertThat(microsizer.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("The equipped attacker can target itself and keeps its equipment bonus")
    void equippedAttackerCanTargetItself() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent microsizer = addMicrosizerReady();
        microsizer.setAttachedTo(attacker.getId());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(attacker.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(1);
        assertThat(gqs.hasCantBeBlocked(gd, attacker)).isTrue();
    }

    @Test
    @DisplayName("Both resolved effects last through the end step and expire in cleanup")
    void resolvedEffectsExpireInCleanup() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent microsizer = addMicrosizerReady();
        microsizer.setAttachedTo(attacker.getId());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();
        harness.passUntil(TurnStep.DECLARE_BLOCKERS);
        gs.declareBlockers(gd, player2, List.of());
        harness.passUntil(TurnStep.END_STEP);

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(1);
        assertThat(gqs.hasCantBeBlocked(gd, target)).isTrue();

        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
        assertThat(gqs.hasCantBeBlocked(gd, target)).isFalse();
    }

    @Test
    @DisplayName("The defending player can't block the targeted attacker")
    void targetedAttackerCannotBeBlocked() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent microsizer = addMicrosizerReady();
        microsizer.setAttachedTo(attacker.getId());
        addCreatureReady(player2, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.handleMultiplePermanentsChosen(player1, List.of(attacker.getId()));
            harness.passBothPriorities();
        });
        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be blocked");
    }

    @Test
    @DisplayName("A +1/+1 counter still applies on top of the 1/1 base power and toughness")
    void counterAppliesOverBasePowerAndToughness() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent microsizer = addMicrosizerReady();
        microsizer.setAttachedTo(attacker.getId());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
    }

    @Test
    @DisplayName("An attack by a creature that isn't equipped doesn't trigger the Equipment")
    void unequippedAttackerDoesNotTrigger() {
        addCreatureReady(player1, new GrizzlyBears());
        Permanent equipped = addCreatureReady(player1, new GrizzlyBears());
        Permanent microsizer = addMicrosizerReady();
        microsizer.setAttachedTo(equipped.getId());
        addCreatureReady(player2, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
    }

    @Test
    @DisplayName("The Equipment's controller chooses the target when an opponent's equipped creature attacks")
    void equipmentControllerChoosesTargetForOpponentsAttacker() {
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        Permanent microsizer = addMicrosizerReady();
        microsizer.setAttachedTo(attacker.getId());

        declareAttackers(player2, List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(attacker.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(1);
        assertThat(gqs.hasCantBeBlocked(gd, attacker)).isTrue();
    }

    private Permanent addMicrosizerReady() {
        Permanent microsizer = harness.addToBattlefieldAndReturn(player1, new AtomicMicrosizer());
        microsizer.setSummoningSick(false);
        return microsizer;
    }

    private void declareEndStep() {
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }
}
