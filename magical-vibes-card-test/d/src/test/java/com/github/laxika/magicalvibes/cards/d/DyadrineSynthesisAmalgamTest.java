package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DyadrineSynthesisAmalgam.class, DockworkerDrone.class})
class DyadrineSynthesisAmalgamTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with a +1/+1 counter for each mana spent to cast it")
    void entersWithCountersEqualToManaSpent() {
        harness.setHand(player1, List.of(new DyadrineSynthesisAmalgam()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0, 3);
        harness.passBothPriorities();

        Permanent dyadrine = findPermanent(player1, "Dyadrine, Synthesis Amalgam");
        assertThat(dyadrine.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
    }

    @Test
    @DisplayName("Removing a +1/+1 counter from each of two creatures draws a card and creates a Robot")
    void removesCountersFromTwoCreaturesDrawsAndCreatesRobot() {
        addCreatureReady(player1, new DyadrineSynthesisAmalgam());
        Permanent first = addCreatureReady(player1, new DockworkerDrone());
        Permanent second = addCreatureReady(player1, new DockworkerDrone());
        first.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        second.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Card drawn = new DockworkerDrone();
        harness.setLibrary(player1, List.of(drawn));
        int startingHandSize = gd.playerHands.get(player1.getId()).size();

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        // Exactly two creatures have a counter, so both are taken without a choice.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerHands.get(player1.getId()))
                .hasSize(startingHandSize + 1)
                .contains(drawn);
        Permanent robot = findPermanents(player1, "Robot").getFirst();
        assertThat(robot.getCard().getPower()).isEqualTo(2);
        assertThat(robot.getCard().getToughness()).isEqualTo(2);
        assertThat(robot.getCard().getType()).isEqualTo(CardType.CREATURE);
        assertThat(robot.getCard().getAdditionalTypes()).contains(CardType.ARTIFACT);
        assertThat(robot.getCard().getSubtypes()).containsExactly(CardSubtype.ROBOT);
        assertThat(robot.getCard().getColors()).isEmpty();
    }

    @Test
    @DisplayName("Declining leaves the counters and the board unchanged")
    void decliningLeavesCountersAndBoardUnchanged() {
        addCreatureReady(player1, new DyadrineSynthesisAmalgam());
        Permanent first = addCreatureReady(player1, new DockworkerDrone());
        Permanent second = addCreatureReady(player1, new DockworkerDrone());
        first.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        second.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(findPermanents(player1, "Robot")).isEmpty();
    }

    @Test
    @DisplayName("Does nothing when fewer than two of your creatures have a +1/+1 counter")
    void doesNothingWhenFewerThanTwoCreaturesHaveCounters() {
        addCreatureReady(player1, new DyadrineSynthesisAmalgam());
        Permanent creature = addCreatureReady(player1, new DockworkerDrone());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(findPermanents(player1, "Robot")).isEmpty();
    }

    @Test
    @DisplayName("Cast with X of 0 still counts the colored mana spent")
    void castingWithZeroXStillCountsColoredManaSpent() {
        harness.setHand(player1, List.of(new DyadrineSynthesisAmalgam()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Dyadrine, Synthesis Amalgam")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Triggers once for several attackers, Dyadrine itself not attacking")
    void triggersOnceForMultipleAttackersWithoutDyadrineAttacking() {
        Permanent dyadrine = addCreatureReady(player1, new DyadrineSynthesisAmalgam());
        Permanent first = addCreatureReady(player1, new DockworkerDrone());
        Permanent second = addCreatureReady(player1, new DockworkerDrone());
        dyadrine.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        first.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Card drawn = new DockworkerDrone();
        harness.setLibrary(player1, List.of(drawn, new DockworkerDrone()));
        int startingHandSize = gd.playerHands.get(player1.getId()).size();

        declareAttackers(player1, List.of(1, 2));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(dyadrine.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(startingHandSize + 1).contains(drawn);
        assertThat(findPermanents(player1, "Robot")).hasSize(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
    }

    @Test
    @DisplayName("An opponent's creature can't supply the second counter")
    void opponentsCreaturesCannotSupplyTheSecondCounter() {
        addCreatureReady(player1, new DyadrineSynthesisAmalgam());
        Permanent own = addCreatureReady(player1, new DockworkerDrone());
        Permanent opposing = addCreatureReady(player2, new DockworkerDrone());
        own.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        opposing.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Card undrawn = new DockworkerDrone();
        harness.setLibrary(player1, List.of(undrawn));
        int startingHandSize = gd.playerHands.get(player1.getId()).size();

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(own.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(opposing.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(startingHandSize).doesNotContain(undrawn);
        assertThat(findPermanents(player1, "Robot")).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
    }

    @Test
    @DisplayName("Doesn't trigger when an opponent attacks")
    void doesNotTriggerWhenOpponentAttacks() {
        Permanent dyadrine = addCreatureReady(player1, new DyadrineSynthesisAmalgam());
        Permanent own = addCreatureReady(player1, new DockworkerDrone());
        addCreatureReady(player2, new DockworkerDrone());
        dyadrine.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        own.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
        assertThat(dyadrine.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(own.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(findPermanents(player1, "Robot")).isEmpty();
    }

    @Test
    @DisplayName("Each counter comes off through the shared removal, which logs it")
    void removesEachCounterThroughTheSharedRemoval() {
        addCreatureReady(player1, new DyadrineSynthesisAmalgam());
        Permanent first = addCreatureReady(player1, new DockworkerDrone());
        Permanent second = addCreatureReady(player1, new DockworkerDrone());
        first.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        second.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setLibrary(player1, List.of(new DockworkerDrone()));

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        gd.gameLog.clear();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.gameLog.stream().map(entry -> entry.plainText())
                .filter(text -> text.contains("removes 1 +1/+1 counter")))
                .hasSize(2);
        assertThat(findPermanents(player1, "Robot")).hasSize(1);
    }

    @Test
    @DisplayName("With three creatures with counters you choose the two that lose one")
    void choosesTwoOfThreeCreaturesWithCounters() {
        addCreatureReady(player1, new DyadrineSynthesisAmalgam());
        Permanent first = addCreatureReady(player1, new DockworkerDrone());
        Permanent second = addCreatureReady(player1, new DockworkerDrone());
        Permanent third = addCreatureReady(player1, new DockworkerDrone());
        first.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        second.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        third.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setLibrary(player1, List.of(new DockworkerDrone()));

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).containsExactlyInAnyOrder(first.getId(), second.getId(), third.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), third.getId()));

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(third.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(findPermanents(player1, "Robot")).hasSize(1);
    }
}
