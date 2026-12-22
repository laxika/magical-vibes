package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BranchingEvolution;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AyarasOathsworn.class, BranchingEvolution.class, GrizzlyBears.class, HardenedScales.class})
class AyarasOathswornTest extends BaseCardTest {

    @Test
    @DisplayName("Gets a counter on combat damage but does not search before reaching four")
    void getsCounterWithoutSearchingBeforeFour() {
        Permanent oathsworn = addReadyOathsworn();
        oathsworn.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Card libraryCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(libraryCard));

        dealCombatDamageAndResolveTrigger(oathsworn);

        assertThat(oathsworn.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Searches for a card when combat damage adds the fourth counter")
    void searchesWhenFourthCounterIsAdded() {
        Permanent oathsworn = addReadyOathsworn();
        oathsworn.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Card libraryCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(libraryCard));

        dealCombatDamageAndResolveTrigger(oathsworn);

        assertThat(oathsworn.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).contains(libraryCard);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Does not trigger when it already has four counters")
    void doesNotTriggerAtFourCounters() {
        Permanent oathsworn = addReadyOathsworn();
        oathsworn.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 4);
        Card libraryCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(libraryCard));

        oathsworn.setAttacking(true);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(oathsworn.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Rechecks the counter limit when the combat damage trigger resolves")
    void doesNothingIfFourthCounterArrivesBeforeResolution() {
        Permanent oathsworn = addReadyOathsworn();
        oathsworn.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Card libraryCard = new AyarasOathsworn();
        harness.setLibrary(player1, List.of(libraryCard));

        dealCombatDamage(oathsworn);
        assertThat(gd.stack).hasSize(1);
        oathsworn.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 4);
        harness.passBothPriorities();

        assertThat(oathsworn.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Uses the current counter count when resolving the trigger")
    void searchesAfterCounterCountChangesToThreeBeforeResolution() {
        Permanent oathsworn = addReadyOathsworn();
        oathsworn.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Card libraryCard = new AyarasOathsworn();
        harness.setLibrary(player1, List.of(libraryCard));

        dealCombatDamage(oathsworn);
        assertThat(gd.stack).hasSize(1);
        oathsworn.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.passBothPriorities();

        assertThat(oathsworn.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerHands.get(player1.getId())).contains(libraryCard);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Reaching four counters with an empty library completes without a choice")
    void emptyLibraryDoesNotPreventFourthCounter() {
        Permanent oathsworn = addReadyOathsworn();
        oathsworn.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.setLibrary(player1, List.of());

        dealCombatDamageAndResolveTrigger(oathsworn);

        assertThat(oathsworn.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Combat damage adds only one counter regardless of the amount of damage")
    void startsWithOneCounterAfterFirstCombatDamage() {
        Permanent oathsworn = addReadyOathsworn();

        dealCombatDamageAndResolveTrigger(oathsworn);

        assertThat(oathsworn.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger with more than four counters")
    void doesNotTriggerAboveFourCounters() {
        Permanent oathsworn = addReadyOathsworn();
        oathsworn.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);

        dealCombatDamage(oathsworn);

        assertThat(oathsworn.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Does not search if it left the battlefield with three counters before resolution")
    void doesNotSearchAfterLeavingTheBattlefield() {
        Permanent oathsworn = addReadyOathsworn();
        oathsworn.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Card libraryCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(libraryCard));

        dealCombatDamage(oathsworn);
        assertThat(gd.stack).hasSize(1);
        harness.sacrifice(oathsworn);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
    }

    @Test
    @CardUsed(BranchingEvolution.class)
    @DisplayName("Does not search when a doubled placement skips from three counters to five")
    void doesNotSearchWhenDoublingSkipsFour() {
        harness.addToBattlefield(player1, new BranchingEvolution());
        Permanent oathsworn = addReadyOathsworn();
        oathsworn.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Card libraryCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(libraryCard));

        dealCombatDamage(oathsworn);
        harness.passBothPriorities();

        assertThat(oathsworn.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
    }

    @Test
    @CardUsed({BranchingEvolution.class, HardenedScales.class})
    @DisplayName("Searches when the chosen replacement order takes it from zero counters to exactly four")
    void searchesAfterReplacementOrderReachesExactlyFour() {
        harness.addToBattlefield(player1, new BranchingEvolution());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent oathsworn = addReadyOathsworn();
        Card libraryCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(libraryCard));

        dealCombatDamage(oathsworn);
        harness.passBothPriorities();

        PendingInteraction.ColorChoice order =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(order).isNotNull();
        assertThat(oathsworn.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.handleListChoice(player1, order.options().stream()
                .filter(option -> option.startsWith("Hardened Scales")).findFirst().orElseThrow());

        assertThat(oathsworn.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerHands.get(player1.getId())).contains(libraryCard);
    }

    private void dealCombatDamage(Permanent oathsworn) {
        oathsworn.setAttacking(true);
        oathsworn.setAttackTarget(player2.getId());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.resolveCombatDamage();
    }

    private Permanent addReadyOathsworn() {
        Permanent oathsworn = harness.addToBattlefieldAndReturn(player1, new AyarasOathsworn());
        oathsworn.setSummoningSick(false);
        return oathsworn;
    }

    private void dealCombatDamageAndResolveTrigger(Permanent oathsworn) {
        oathsworn.setAttacking(true);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
