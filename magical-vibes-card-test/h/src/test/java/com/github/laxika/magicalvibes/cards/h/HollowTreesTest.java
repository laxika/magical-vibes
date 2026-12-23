package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.m.Manabarbs;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HollowTrees.class, Manabarbs.class})
class HollowTreesTest extends BaseCardTest {
    @Test
    @DisplayName("Hollow Trees enters the battlefield tapped")
    void entersTapped() {
        harness.setHand(player1, List.of(new HollowTrees()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.playLand(player1, 0);

        assertThat(findPermanent(player1, "Hollow Trees").isTapped()).isTrue();
    }
    @Test
    @DisplayName("Upkeep adds a storage counter while the land is tapped")
    void upkeepAddsStorageCounterWhileTapped() {
        Permanent trees = harness.addToBattlefieldAndReturn(player1, new HollowTrees());
        trees.tap();

        // player2 ends their turn; on player1's untap step decline to untap (keep it tapped),
        // then the upkeep trigger sees a tapped land and puts a storage counter on it.
        beginPlayer1UntapChoice();
        harness.handleMayAbilityChosen(player1, false); // choose NOT to untap
        harness.passUntil(player1, TurnStep.UPKEEP); // untap → upkeep, trigger onto the stack
        resolveAllTriggers();

        assertThat(trees.getCounterCount(CounterType.STORAGE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Controller may choose to untap Hollow Trees")
    void controllerMayChooseToUntap() {
        Permanent trees = harness.addToBattlefieldAndReturn(player1, new HollowTrees());
        trees.tap();

        beginPlayer1UntapChoice();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(trees.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Upkeep adds no storage counter while the land is untapped")
    void upkeepAddsNoCounterWhileUntapped() {
        Permanent trees = harness.addToBattlefieldAndReturn(player1, new HollowTrees());

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(trees.getCounterCount(CounterType.STORAGE)).isZero();
    }

    @Test
    @DisplayName("Upkeep trigger occurs only during Hollow Trees' controller's upkeep")
    void upkeepDoesNotTriggerDuringOpponentsUpkeep() {
        Permanent trees = harness.addToBattlefieldAndReturn(player1, new HollowTrees());
        trees.tap();

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(trees.getCounterCount(CounterType.STORAGE)).isZero();
    }

    @Test
    @DisplayName("Upkeep trigger does nothing if Hollow Trees becomes untapped before resolution")
    void upkeepTriggerDoesNothingIfTreesBecomeUntappedBeforeResolution() {
        Permanent trees = harness.addToBattlefieldAndReturn(player1, new HollowTrees());
        trees.tap();

        beginPlayer1UntapChoice();
        harness.handleMayAbilityChosen(player1, false);
        harness.passUntil(player1, TurnStep.UPKEEP);

        assertThat(gd.stack).hasSize(1);
        trees.untap();
        resolveAllTriggers();

        assertThat(trees.getCounterCount(CounterType.STORAGE)).isZero();
    }
    @Test
    @DisplayName("Removing all storage counters adds that much green mana")
    void removingAllCountersAddsThatMuchGreen() {
        Permanent trees = addTreesWithCounters(3);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "3");

        assertThat(greenMana()).isEqualTo(3);
        assertThat(trees.getCounterCount(CounterType.STORAGE)).isZero();
        assertThat(trees.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Choosing to untap prevents the upkeep storage trigger")
    void choosingToUntapPreventsUpkeepTrigger() {
        Permanent trees = harness.addToBattlefieldAndReturn(player1, new HollowTrees());
        trees.tap();

        beginPlayer1UntapChoice();
        harness.handleMayAbilityChosen(player1, true);
        harness.passUntil(player1, TurnStep.UPKEEP);

        assertThat(trees.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(trees.getCounterCount(CounterType.STORAGE)).isZero();
    }

    @Test
    @DisplayName("Mana resolves immediately above an upkeep trigger and retapping satisfies its condition")
    void manaAbilityResolvesImmediatelyWhileUpkeepTriggerIsPending() {
        Permanent trees = addTreesWithCounters(3);
        trees.tap();

        beginPlayer1UntapChoice();
        harness.handleMayAbilityChosen(player1, false);
        harness.passUntil(player1, TurnStep.UPKEEP);
        assertThat(gd.stack).hasSize(1);

        trees.untap();
        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "2");

        assertThat(greenMana()).isEqualTo(2);
        assertThat(trees.isTapped()).isTrue();
        assertThat(trees.getCounterCount(CounterType.STORAGE)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        assertThat(trees.getCounterCount(CounterType.STORAGE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Removing fewer counters than present keeps the rest")
    void removingSomeCountersKeepsTheRest() {
        Permanent trees = addTreesWithCounters(3);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "1");

        assertThat(greenMana()).isEqualTo(1);
        assertThat(trees.getCounterCount(CounterType.STORAGE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Removing zero counters produces no mana but still taps the land")
    void removingZeroCountersProducesNoMana() {
        Permanent trees = addTreesWithCounters(3);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "0");

        assertThat(greenMana()).isZero();
        assertThat(trees.getCounterCount(CounterType.STORAGE)).isEqualTo(3);
        assertThat(trees.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The mana ability cannot be activated while Hollow Trees is tapped")
    void cannotActivateManaAbilityWhileTapped() {
        Permanent trees = addTreesWithCounters(3);
        trees.tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
    }

    @Test
    @DisplayName("Activating with no storage counters produces no mana and no choice")
    void activatingWithNoCountersProducesNoMana() {
        Permanent trees = addTreesWithCounters(0);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(greenMana()).isZero();
        assertThat(trees.isTapped()).isTrue();
    }
    private void beginPlayer1UntapChoice() {
        harness.forceActivePlayer(player2);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.UNTAP);
    }

    private Permanent addTreesWithCounters(int counters) {
        Permanent trees = harness.addToBattlefieldAndReturn(player1, new HollowTrees());
        trees.setSummoningSick(false);
        if (counters > 0) {
            trees.setCounterCount(CounterType.STORAGE, counters);
        }
        return trees;
    }

    private int greenMana() {
        return gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN);
    }

    @Test
    @DisplayName("Removing no counters produces no mana, so Manabarbs doesn't trigger; removing one does (CR 106.12a)")
    void manabarbsTriggersOnlyWhenACounterIsRemoved() {
        Permanent trees = harness.addToBattlefieldAndReturn(player1, new HollowTrees());
        harness.addToBattlefield(player2, new Manabarbs());
        trees.setCounterCount(CounterType.STORAGE, 1);
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "0");
        resolveAllTriggers();
        harness.assertLife(player1, 20);

        trees.untap();
        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "1");
        resolveAllTriggers();
        harness.assertLife(player1, 19);
    }
}
