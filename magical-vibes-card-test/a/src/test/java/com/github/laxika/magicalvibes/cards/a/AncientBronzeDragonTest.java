package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.o.Owlbear;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AncientBronzeDragon.class, Owlbear.class})
class AncientBronzeDragonTest extends BaseCardTest {

    @Test
    @DisplayName("Combat damage puts counters equal to the roll on each of two target creatures")
    void combatDamagePutsTheRollAmountOfCountersOnUpToTwoCreatures() {
        harness.forceDieRolls(7);
        addCreatureReady(player1, new AncientBronzeDragon());
        Permanent firstTarget = addCreatureReady(player1, new Owlbear());
        Permanent secondTarget = addCreatureReady(player2, new Owlbear());

        declareAttackers(List.of(0));
        resolveAllTriggers();
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(firstTarget.getId(), secondTarget.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(firstTarget.getId(), secondTarget.getId()));
        resolveAllTriggers();

        assertThat(firstTarget.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(7);
        assertThat(secondTarget.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(7);
    }

    @Test
    @DisplayName("The controller may choose no target creatures")
    void combatDamageMayChooseNoCreatures() {
        harness.forceDieRolls(20);
        addCreatureReady(player1, new AncientBronzeDragon());
        Permanent target = addCreatureReady(player2, new Owlbear());

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Targets are chosen after the roll and the Dragon can be the only target")
    void mayChooseOnlyTheDragonAfterSeeingTheRoll() {
        harness.forceDieRolls(1);
        Permanent dragon = addCreatureReady(player1, new AncientBronzeDragon());
        Permanent otherCreature = addCreatureReady(player2, new Owlbear());

        declareAttackers(List.of(0));
        resolveAllTriggers();
        assertThat(gameLogContains("rolls a d20 for Ancient Bronze Dragon: 1.")).isTrue();
        assertThat(dragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.handleMultiplePermanentsChosen(player1, List.of(dragon.getId()));
        resolveAllTriggers();

        assertThat(dragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(otherCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A natural 20 puts twenty counters on each target creature")
    void naturalTwentyPutsTwentyCountersOnEachChosenCreature() {
        harness.forceDieRolls(20);
        Permanent dragon = addCreatureReady(player1, new AncientBronzeDragon());
        Permanent target = addCreatureReady(player2, new Owlbear());

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player1, List.of(dragon.getId(), target.getId()));
        resolveAllTriggers();

        assertThat(dragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(20);
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(20);
    }

    @Test
    @DisplayName("The remaining target still gets counters when the other target has left")
    void remainingTargetGetsCountersWhenTheOtherTargetLeavesBeforeResolution() {
        harness.forceDieRolls(12);
        addCreatureReady(player1, new AncientBronzeDragon());
        Permanent firstTarget = addCreatureReady(player1, new Owlbear());
        Permanent secondTarget = addCreatureReady(player2, new Owlbear());

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player1, List.of(firstTarget.getId(), secondTarget.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(firstTarget);
        gd.playerGraveyards.get(player1.getId()).add(firstTarget.getCard());
        resolveAllTriggers();

        assertThat(firstTarget.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(secondTarget.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(12);
    }

    @Test
    @DisplayName("Combat damage to a blocker does not roll a die")
    void blockedDragonDoesNotRoll() {
        Permanent attacker = addCreatureReady(player1, new AncientBronzeDragon());
        Permanent blocker = addCreatureReady(player2, new AncientBronzeDragon());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gameLogContains("rolls a d20")).isFalse();
        assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(blocker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Ancient Bronze Dragon");
        harness.assertInGraveyard(player2, "Ancient Bronze Dragon");
        assertThat(harness.diceRolled()).isEmpty();
    }

    @Test
    @DisplayName("The Dragon's controller chooses the targets when player two attacks")
    void opponentControlledDragonLetsItsControllerChoose() {
        harness.forceDieRolls(9);
        Permanent dragon = addCreatureReady(player2, new AncientBronzeDragon());

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player2, List.of(dragon.getId()));
        resolveAllTriggers();

        assertThat(dragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(9);
    }

    @Test
    @DisplayName("The target gets the full roll in counters when the Dragon leaves before they are placed")
    void targetGetsCountersWhenTheDragonLeavesBeforeResolution() {
        harness.forceDieRolls(8);
        Permanent dragon = addCreatureReady(player1, new AncientBronzeDragon());
        Permanent target = addCreatureReady(player1, new Owlbear());

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(dragon);
        gd.playerGraveyards.get(player1.getId()).add(dragon.getCard());
        resolveAllTriggers();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(8);
    }
}
