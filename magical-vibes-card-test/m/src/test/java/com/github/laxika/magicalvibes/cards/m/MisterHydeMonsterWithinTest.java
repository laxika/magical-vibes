package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MisterHydeMonsterWithin.class, GrizzlyBears.class, Forest.class})
class MisterHydeMonsterWithinTest extends BaseCardTest {

    @Test
    @DisplayName("The first mode puts a +1/+1 counter on Mister Hyde")
    void putsPlusOnePlusOneCounterOnMisterHyde() {
        MisterHydeMonsterWithin hydeCard = new MisterHydeMonsterWithin();
        var hyde = harness.addToBattlefieldAndReturn(player1, hydeCard);

        resolveUpkeepTrigger("Put a +1/+1 counter on Mister Hyde.");

        assertThat(hyde.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The second mode removes a counter from the chosen creature and draws a card")
    void removesCounterFromChosenCreatureAndDraws() {
        var hyde = harness.addToBattlefieldAndReturn(player1, new MisterHydeMonsterWithin());
        hyde.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        var bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bear.setCounterCount(CounterType.CHARGE, 1);
        harness.setHand(player1, List.of());
        Forest libraryCard = new Forest();
        harness.setLibrary(player1, List.of(libraryCard));

        resolveUpkeepTrigger("Remove a counter from a creature you control. If you do, draw a card.");

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactlyInAnyOrder(hyde.getId(), bear.getId());
        harness.handlePermanentChosen(player1, bear.getId());

        assertThat(bear.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(gd.playerHands.get(player1.getId()).stream().map(card -> card.getId()).toList())
                .containsExactly(libraryCard.getId());
        assertThat(hyde.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The mode is chosen as the trigger goes on the stack")
    void choosesModeBeforePlayersCanRespondToUpkeepTrigger() {
        harness.addToBattlefield(player1, new MisterHydeMonsterWithin());

        advanceToUpkeep(player1);

        var choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.options()).containsExactly(
                "Put a +1/+1 counter on Mister Hyde.",
                "Remove a counter from a creature you control. If you do, draw a card.");
        harness.handleListChoice(player1, "Put a +1/+1 counter on Mister Hyde.");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A creature with two kinds of counters asks which kind loses one, then draws")
    void allowsChoosingCounterTypeBeforeRemovingOneAndDrawing() {
        var hyde = harness.addToBattlefieldAndReturn(player1, new MisterHydeMonsterWithin());
        hyde.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        hyde.setCounterCount(CounterType.STUN, 1);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest()));

        // The only creature with counters is chosen unasked; which kind loses one is asked.
        resolveUpkeepTrigger("Remove a counter from a creature you control. If you do, draw a card.");

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(hyde.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(hyde.getCounterCount(CounterType.STUN)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();

        harness.handleListChoice(player1, "Remove 1 stun counters");

        assertThat(hyde.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(hyde.getCounterCount(CounterType.STUN)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("The only creature with a counter loses exactly one, unasked, and you draw")
    void removesExactlyOneCounterFromMisterHydeAndDraws() {
        var hyde = harness.addToBattlefieldAndReturn(player1, new MisterHydeMonsterWithin());
        hyde.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setHand(player1, List.of());
        Forest libraryCard = new Forest();
        harness.setLibrary(player1, List.of(libraryCard));

        resolveUpkeepTrigger("Remove a counter from a creature you control. If you do, draw a card.");

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(hyde.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(libraryCard);
    }

    @Test
    @DisplayName("Doesn't draw when only opposing creatures and your noncreatures have counters")
    void doesNotDrawWhenOnlyOpposingCreaturesAndOwnNoncreaturesHaveCounters() {
        harness.addToBattlefield(player1, new MisterHydeMonsterWithin());
        var opponentHyde = harness.addToBattlefieldAndReturn(player2, new MisterHydeMonsterWithin());
        opponentHyde.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        var forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        forest.setCounterCount(CounterType.CHARGE, 1);
        harness.setHand(player1, List.of());
        Forest libraryCard = new Forest();
        harness.setLibrary(player1, List.of(libraryCard));

        resolveUpkeepTrigger("Remove a counter from a creature you control. If you do, draw a card.");

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
        assertThat(opponentHyde.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(forest.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Doesn't trigger during an opponent's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        var hyde = harness.addToBattlefieldAndReturn(player1, new MisterHydeMonsterWithin());

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(hyde.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void resolveUpkeepTrigger(String mode) {
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleListChoice(player1, mode);
        harness.passBothPriorities();
    }
}
