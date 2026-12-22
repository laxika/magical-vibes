package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BanditsHaul.class, GrizzlyBears.class, Shock.class})
class BanditsHaulTest extends BaseCardTest {

    @Test
    @DisplayName("Puts a loot counter on itself when its controller commits a crime")
    void crimeAddsLootCounter() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());

        commitCrime();

        assertThat(haul.getCounterCount(CounterType.LOOT)).isEqualTo(1);
    }

    @Test
    @DisplayName("The crime trigger fires only once each turn")
    void crimeTriggerFiresOnlyOnceEachTurn() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        castCrimeSpell();
        castCrimeSpell();

        assertThat(haul.getCounterCount(CounterType.LOOT)).isEqualTo(1);
    }

    @Test
    @DisplayName("Removing two loot counters draws a card")
    void removingTwoLootCountersDrawsCard() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        haul.setCounterCount(CounterType.LOOT, 2);
        harness.setLibrary(player1, List.of(new Shock()));
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(haul.getCounterCount(CounterType.LOOT)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore + 1);
        assertThat(haul.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The draw ability requires two loot counters")
    void drawAbilityRequiresTwoLootCounters() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        haul.setCounterCount(CounterType.LOOT, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Tapping it adds one mana of the chosen color")
    void tapsForAnyColor() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(haul.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    private void commitCrime() {
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        castCrimeSpell();
    }

    private void castCrimeSpell() {
        harness.castAndResolveInstant(player1, 0, player2.getId());
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Targeting an opponent's creature is a crime that adds a loot counter")
    void targetingOpponentsCreatureAddsLootCounter() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, bears.getId());
        resolveAllTriggers();

        assertThat(haul.getCounterCount(CounterType.LOOT)).isEqualTo(1);
    }

    @Test
    @DisplayName("Targeting your own creature is not a crime")
    void targetingOwnCreatureAddsNoLootCounter() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, bears.getId());
        resolveAllTriggers();

        assertThat(haul.getCounterCount(CounterType.LOOT)).isZero();
    }

    @Test
    @DisplayName("The draw ability can't be activated while Bandit's Haul is tapped")
    void drawAbilityRequiresUntappedHaul() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        haul.setCounterCount(CounterType.LOOT, 2);
        haul.tap();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(haul.getCounterCount(CounterType.LOOT)).isEqualTo(2);
    }

    @Test
    @DisplayName("The loot counter is added before the spell that committed the crime resolves")
    void crimeCounterResolvesBeforeCrimeSpell() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.castInstant(player1, 0, player2.getId());

        assertThat(haul.getCounterCount(CounterType.LOOT)).isZero();
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(haul.getCounterCount(CounterType.LOOT)).isEqualTo(1);
        harness.assertLife(player2, lifeBefore);
        resolveAllTriggers();
        harness.assertLife(player2, lifeBefore - 2);
    }

    @Test
    @DisplayName("A second crime while the first trigger is on the stack doesn't trigger again")
    void secondCrimeBeforeFirstTriggerResolvesDoesNotTriggerAgain() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, player2.getId());
        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(haul.getCounterCount(CounterType.LOOT)).isEqualTo(1);
    }

    @Test
    @DisplayName("Targeting yourself is not a crime and doesn't use up the once each turn trigger")
    void targetingYourselfDoesNotUseCrimeTrigger() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveInstant(player1, 0, player1.getId());
        resolveAllTriggers();
        assertThat(haul.getCounterCount(CounterType.LOOT)).isZero();

        castCrimeSpell();
        assertThat(haul.getCounterCount(CounterType.LOOT)).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent's crime doesn't add a loot counter")
    void opponentsCrimeDoesNotTriggerYourHaul() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());
        resolveAllTriggers();

        assertThat(haul.getCounterCount(CounterType.LOOT)).isZero();
    }

    @Test
    @DisplayName("Each Bandit's Haul triggers once each turn on its own")
    void eachHaulHasItsOwnOncePerTurnTrigger() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        castCrimeSpell();
        castCrimeSpell();

        assertThat(first.getCounterCount(CounterType.LOOT)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.LOOT)).isEqualTo(1);
    }

    @Test
    @DisplayName("The crime trigger can trigger again on the opponent's turn")
    void crimeTriggerResetsOnOpponentsTurn() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        commitCrime();

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.UPKEEP);
        commitCrime();

        assertThat(haul.getCounterCount(CounterType.LOOT)).isEqualTo(2);
    }

    @Test
    @DisplayName("The draw ability's costs are paid on activation and remove exactly two loot counters")
    void drawCostsArePaidBeforeResolutionAndRemoveExactlyTwoCounters() {
        Permanent haul = harness.addToBattlefieldAndReturn(player1, new BanditsHaul());
        haul.setCounterCount(CounterType.LOOT, 3);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(haul.getCounterCount(CounterType.LOOT)).isEqualTo(1);
        assertThat(haul.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }
}
