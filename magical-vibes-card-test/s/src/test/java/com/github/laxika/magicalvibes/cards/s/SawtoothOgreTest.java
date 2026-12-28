package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.t.TolarianSerpent;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SawtoothOgre.class, StripedBears.class, TolarianSerpent.class})
class SawtoothOgreTest extends BaseCardTest {

    @Test
    @DisplayName("When Sawtooth Ogre becomes blocked, the blocker is dealt 1 damage at end of combat")
    void becomesBlockedDamagesBlocker() {
        addCreatureReady(player1, new SawtoothOgre());
        Permanent blocker = addCreatureReady(player2, new StripedBears());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities(); // resolve the becomes-blocked trigger

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                .anyMatch(a -> blocker.getId().equals(a.watchedPermanentId()));
        assertThat(blocker.getMarkedDamage()).isZero();

        leaveEndOfCombat();

        assertThat(blocker.getMarkedDamage()).isEqualTo(1);
        harness.assertOnBattlefield(player2, "Striped Bears");
    }

    @Test
    @DisplayName("When Sawtooth Ogre blocks, the attacker is dealt 1 damage at end of combat")
    void blocksDamagesAttacker() {
        Permanent attacker = addCreatureReady(player1, new StripedBears());
        addCreatureReady(player2, new SawtoothOgre());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities(); // resolve the block trigger

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                .anyMatch(a -> attacker.getId().equals(a.watchedPermanentId()));

        leaveEndOfCombat();

        assertThat(attacker.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Each blocker is dealt 1 damage when Sawtooth Ogre is blocked by two creatures")
    void damagesEachBlocker() {
        addCreatureReady(player1, new SawtoothOgre());
        Permanent firstBlocker = addCreatureReady(player2, new StripedBears());
        Permanent secondBlocker = addCreatureReady(player2, new StripedBears());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));
        resolveAllTriggers();

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT))
                .anyMatch(a -> firstBlocker.getId().equals(a.watchedPermanentId()))
                .anyMatch(a -> secondBlocker.getId().equals(a.watchedPermanentId()));

        leaveEndOfCombat();

        assertThat(firstBlocker.getMarkedDamage()).isEqualTo(1);
        assertThat(secondBlocker.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Nothing is scheduled when Sawtooth Ogre neither blocks nor is blocked")
    void noDamageOutsideCombat() {
        addCreatureReady(player1, new SawtoothOgre());
        Permanent blocker = addCreatureReady(player2, new StripedBears());

        leaveEndOfCombat();

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT)).isEmpty();
        assertThat(blocker.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("The delayed damage still resolves if Sawtooth Ogre leaves during combat")
    void delayedDamageSurvivesSourceLeaving() {
        addCreatureReady(player1, new SawtoothOgre());
        Permanent blocker = addCreatureReady(player2, new TolarianSerpent());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities(); // resolve the becomes-blocked trigger

        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertInGraveyard(player1, "Sawtooth Ogre");
        assertThat(blocker.getMarkedDamage()).isEqualTo(3);
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        assertThat(blocker.getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("Delayed damage uses the stack and allows responses at end of combat")
    void delayedDamageAllowsResponsesAtEndOfCombat() {
        Permanent attacker = addCreatureReady(player1, new TolarianSerpent());
        addCreatureReady(player2, new SawtoothOgre());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveAllTriggers();

        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertInGraveyard(player2, "Sawtooth Ogre");
        assertThat(attacker.getMarkedDamage()).isEqualTo(3);
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        assertThat(attacker.getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("An unblocked attack does not create delayed damage")
    void unblockedAttackDoesNotCreateDelayedDamage() {
        addCreatureReady(player1, new SawtoothOgre());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of());
        harness.passUntil(TurnStep.END_OF_COMBAT);

        harness.assertLife(player2, 17);
        assertThat(gd.stack).isEmpty();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_OF_COMBAT)).isEmpty();
    }

    private void leaveEndOfCombat() {
        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);
    }
}
